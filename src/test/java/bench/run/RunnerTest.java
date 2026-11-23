package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.scenario.ScenarioParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The event log format and hash of docs/BUILD_PLAN.md M5, expectations not met, and the contrast column of
 * rules/RULES.csv run as edited scenarios.
 */
class RunnerTest {

    @TempDir
    Path dir;

    private static RunResult shipped(String name) {
        return Runner.run(ScenarioParser.parse(Path.of("scenarios", name + ".txt")), 42, Runner::bondingGateway);
    }

    @Test
    void theHashIsSha256OfTheLinesJoinedWithLineFeedsInUtf8() {
        String abc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        assertEquals(abc, EventLog.sha256(List.of("abc")));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", EventLog.sha256(List.of()));
        assertEquals(EventLog.sha256(List.of("a\nb")), EventLog.sha256(List.of("a", "b")));
    }

    @Test
    void theLogHasOneLinePerEventInRunOrderThenTheSummary() {
        RunResult trap = shipped("failback-trap");
        List<String> firstLines = List.of("0 start active eth0", "1050 inject carrier-down eth0",
                "1050 lost CARRIER_DOWN", "1060 lost CARRIER_DOWN", "1070 lost CARRIER_DOWN", "1080 lost CARRIER_DOWN",
                "1090 lost CARRIER_DOWN", "1100 note eth0 DOWN: carrier gone",
                "1100 active eth0 cell0 active link disabled", "2030 inject carrier-up eth0 warmup 500");
        assertEquals(firstLines, trap.eventLog().subList(0, 10));
        assertEquals("end sent 350 delivered 322 lost 28 changes 2", trap.eventLog().get(trap.eventLog().size() - 1));
        assertEquals(List.of(new ChangeEvent(1100, "eth0", "cell0", "active link disabled"),
                new ChangeEvent(2300, "cell0", "eth0", "primary enabled, primary_reselect always")), trap.changes());
        assertEquals(EventLog.sha256(trap.eventLog()), trap.sha256());
    }

    @Test
    void eachExpectationNotMetSaysWhatTheRunShowed() throws IOException {
        List<String> lines = new ArrayList<>(List.of("name wrong", "story A test file.", "duration 1000",
                "randomness no", "link eth0 speed 1000 duplex full", "link cell0 speed 50 duplex full",
                "at 150 carrier-down eth0", "expect active eth0 at 200", "expect active none at 50",
                "expect changes 2", "expect lost 0", "expect lost at-most 4", "expect no-change between 150 200",
                "expect lost at-most 5"));
        Path file = dir.resolve("wrong.txt");
        Files.write(file, lines, StandardCharsets.UTF_8);
        RunResult result = Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway);
        List<String> shown = new ArrayList<>();
        for (ExpectationResult check : result.results()) {
            shown.add(check.met() + " " + check.expected() + " | " + check.actual());
        }
        assertEquals(List.of("false active eth0 at 200 | active cell0 at 200",
                "false active none at 50 | active eth0 at 50", "false changes 2 | changes 1", "false lost 0 | lost 5",
                "false lost at-most 4 | lost 5", "false no-change between 150 200 | 1 changes between 150 200",
                "true lost at-most 5 | lost 5"), shown);
        assertFalse(result.allMet());
    }

    /**
     * Teeth for the contrast column of rules/RULES.csv. For each rule whose "rule ignored" case one edited line of
     * its scenario can stand in for, the edited run gives the link changes and packets lost the contrast states
     * (figures from that column and oracle/NOTES.md section 5) and fails at least one of the scenario's own
     * expectations, so they would catch the rule being ignored. R04 and R06 use 300 for an uncut 250 or 290: either
     * way the wait ends at the next poll. R07 has the same contrast run as R08. R11, R13 and R14 would need a rule
     * switched off in the model, and R18 is the hand-written extension, so they are not here.
     */
    @ParameterizedTest(name = "{0} {1} with \"{3}\": {4} changes, {5} lost, and its expectations catch it")
    @CsvSource(delimiter = '|', textBlock = """
            R01 | clean-failover        | option miimon 100               | option miimon 0                 | 0 | 195
            R02 | monitoring-off        | option miimon 0                 | option miimon 100               | 1 | 5
            R03 | downdelay-wait        | option downdelay 200            | option downdelay 0              | 1 | 5
            R04 | downdelay-rounding    | option downdelay 250            | option downdelay 300            | 1 | 35
            R05 | failback-always       | option updelay 200              | option updelay 0                | 4 | 5
            R06 | updelay-rounding      | option updelay 290              | option updelay 300              | 2 | 5
            R08 | failback-always       | option primary_reselect always  | option primary_reselect failure | 1 | 5
            R09 | failback-better-equal | option primary_reselect better  | option primary_reselect always  | 2 | 5
            R10 | failback-failure      | option primary_reselect failure | option primary_reselect always  | 2 | 5
            R12 | depot-boot            | option primary eth0             | # no primary                    | 0 | 0
            R15 | failback-trap-fixed   | option updelay 600              | option updelay 200              | 2 | 28
            R16 | bouncing-link         | option updelay 300              | option updelay 0                | 6 | 15
            R17 | silent-link           | at 1050 silent cell0 on         | at 1050 carrier-down cell0      | 1 | 5
            """)
    void eachContrastRunGivesItsOutcomeAndFailsTheScenarioExpectations(String rule, String name, String line,
            String edit, int changes, int lost) throws IOException {
        String text = Files.readString(Path.of("scenarios", name + ".txt"), StandardCharsets.UTF_8);
        assertTrue(text.contains(line + "\n"), name + " has no line " + line);
        Path file = dir.resolve(name + ".txt");
        Files.writeString(file, text.replace(line + "\n", edit + "\n"), StandardCharsets.UTF_8);
        RunResult result = Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway);
        assertEquals(changes, result.changes().size(), rule + " link changes");
        assertEquals(lost, result.lost(), rule + " packets lost");
        assertFalse(result.allMet(), rule + ": the edited run still meets every expectation of " + name);
    }
}
