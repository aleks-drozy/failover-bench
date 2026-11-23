package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import bench.report.Counts;
import bench.report.SampleOutput;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.ScenarioParser;

class MainTest {

    private final ByteArrayOutputStream printed = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(printed, true, UTF_8);

    private List<String> lines() {
        return printed.toString(UTF_8).lines().toList();
    }

    private static RunResult failbackTrap() {
        return Runner.run(ScenarioParser.parse(Path.of("scenarios", "failback-trap.txt")), 42, Runner::bondingGateway);
    }

    @Test
    void noArgumentsRunsTheDemoWithTheModelSentenceFirstThenTheTimelineReplayTableAndReadiness() {
        assertEquals(0, Main.run(new String[] {}, out));
        List<String> lines = lines();
        assertTrue(lines.get(0).contains("a model of the documented Linux bonding active-backup rules, not tested "
                + "against a Linux kernel"), lines.get(0));
        List<String> words = lines.stream().map(line -> line.strip().replaceAll(" +", " ")).toList();
        assertEquals(List.of("1050 wired uplink loses its cable eth0",
                "1050-1090 5 packets lost: active link has no carrier, still in use eth0",
                "1100 traffic moves to cellular modem 1 cell0",
                "2030 wired uplink has its cable back, passes nothing until 2530 cell0",
                "2300 traffic moves back to wired uplink eth0",
                "2300-2520 23 packets lost: active link has carrier but passes nothing eth0",
                "lost to the trap: 23 with up delay 200 ms, 0 with up delay 600 ms (whole run: 28 and 5)",
                "replay: demo replay failback-trap --seed 42 (log sha256 " + failbackTrap().sha256().substring(0, 16)
                        + ") (.\\demo.cmd on Windows, ./demo.sh elsewhere)",
                "SCENARIO RULES CHANGES LOST MET"), words.subList(3, 12));
        assertTrue(words.contains("failback-trap R15 2 28 6 of 6"), words.toString());
        assertTrue(words.contains("failback-better-faster R09 2 5 5 of 5"), words.toString());
        assertEquals("READINESS READY", lines.get(lines.size() - 1));
    }

    @Test
    void countsAndSamplePrintTheirBlocksAndExitZero() {
        assertEquals(0, Main.run(new String[] {"counts"}, out));
        assertEquals(0, Main.run(new String[] {"sample", "headline"}, out));
        assertEquals(0, Main.run(new String[] {"sample", "table"}, out));
        assertEquals(Counts.block() + SampleOutput.headline() + SampleOutput.table(), printed.toString(UTF_8));
    }

    @Test
    void replayPrintsTheEventLogThenItsHashAsTheLastLine() {
        RunResult expected = failbackTrap();
        assertEquals(0, Main.run(new String[] {"replay", "failback-trap", "--seed", "42"}, out));
        List<String> lines = lines();
        assertEquals(expected.eventLog(), lines.subList(0, lines.size() - 1));
        assertEquals("sha256 " + expected.sha256(), lines.get(lines.size() - 1));
    }

    @Test
    void runExitsZeroWhenEveryExpectationIsMetAndOneWhenOneIsNot(@TempDir Path dir) throws IOException {
        assertEquals(0, Main.run(new String[] {"run", "failback-trap"}, out));
        assertEquals("expectations met 6 of 6", lines().get(lines().size() - 1));
        printed.reset();
        Path wrong = dir.resolve("wrong.txt");
        Files.write(wrong, List.of("name wrong", "story A test file.", "duration 1000", "randomness no",
                "link eth0 speed 1000 duplex full", "link cell0 speed 50 duplex full", "at 150 carrier-down eth0",
                "expect lost 0", "expect changes 1"), UTF_8);
        assertEquals(1, Main.runFile(wrong, 42, false, out));
        assertEquals(List.of("NOT MET: expect lost 0 (run: lost 5)", "met: expect changes 1 (run: changes 1)",
                "expectations met 1 of 2"), lines().subList(lines().size() - 3, lines().size()));
    }

    @Test
    void usageAndParseErrorsExitTwo(@TempDir Path dir) throws IOException {
        String[][] badUsage = {{"replay", "failback-trap"}, {"run", "failback-trap", "--seed", "x"}, {"run", "../pom"},
            {"nonsense"}, {"demo", "now"}, {"counts", "all"}, {"sample"}, {"sample", "readme"}};
        for (String[] args : badUsage) {
            assertEquals(2, Main.run(args, out), String.join(" ", args));
        }
        assertEquals(Collections.nCopies(badUsage.length, Main.USAGE), lines());
        printed.reset();
        assertEquals(2, Main.run(new String[] {"replay", "runtime-reselect-change", "--seed", "42"}, out));
        assertEquals(List.of("no scenario named runtime-reselect-change (run it from the repo root)"), lines());
        printed.reset();
        Path broken = dir.resolve("broken.txt");
        Files.write(broken, List.of("name broken"), UTF_8);
        assertEquals(2, Main.runFile(broken, 42, true, out));
        assertEquals(1, lines().size());
        assertTrue(lines().get(0).endsWith("broken.txt line 1: missing directive story"), lines().toString());
    }
}
