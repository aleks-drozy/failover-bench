package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import bench.scenario.ScenarioParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The event log format and hash of docs/BUILD_PLAN.md M5, the longest outage, and expectations not met. */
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
        List<String> firstLines = List.of("1050 inject carrier-down eth0", "1050 lost CARRIER_DOWN",
                "1060 lost CARRIER_DOWN", "1070 lost CARRIER_DOWN", "1080 lost CARRIER_DOWN", "1090 lost CARRIER_DOWN",
                "1100 note eth0 DOWN: carrier gone", "1100 active eth0 cell0 active link disabled",
                "2030 inject carrier-up eth0 warmup 500");
        assertEquals(firstLines, trap.eventLog().subList(0, 9));
        assertEquals("end sent 350 delivered 322 lost 28 changes 2", trap.eventLog().get(trap.eventLog().size() - 1));
        assertEquals(List.of(new ChangeEvent(1100, "eth0", "cell0", "active link disabled"),
                new ChangeEvent(2300, "cell0", "eth0", "primary enabled, primary_reselect always")), trap.changes());
        assertEquals(EventLog.sha256(trap.eventLog()), trap.sha256());
    }

    /** From the first lost packet to the next packet sent, across loss reasons, or to the end of the run. */
    @Test
    void theLongestOutageSpansLossReasonsAndRunsToTheEnd() {
        assertEquals(230, shipped("failback-trap").longestOutageMs());
        RunResult allDown = shipped("all-down-first-up");
        assertEquals(List.of("CARRIER_DOWN", "NO_ACTIVE_LINK"), List.of(allDown.lossRuns().get(0).reason(),
                allDown.lossRuns().get(1).reason()));
        assertEquals(2100 - 1150, allDown.longestOutageMs());
        assertEquals(3000 - 1050, shipped("monitoring-off").longestOutageMs());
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
        assertEquals(50, result.longestOutageMs());
    }
}
