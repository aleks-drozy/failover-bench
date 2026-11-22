package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import bench.report.Counts;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.ScenarioParser;

class MainTest {

    private final ByteArrayOutputStream printed = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(printed, true, StandardCharsets.UTF_8);

    private List<String> lines() {
        return printed.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    void replayPrintsTheEventLogThenItsHashAsTheLastLine() {
        Path file = Path.of("scenarios", "failback-trap.txt");
        RunResult expected = Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway);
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
                "expect lost 0", "expect changes 1"), StandardCharsets.UTF_8);
        assertEquals(1, Main.runFile(wrong, 42, false, out));
        assertTrue(lines().contains("NOT MET: expect lost 0 (run: lost 5)"), lines().toString());
        assertTrue(lines().contains("met: expect changes 1 (run: changes 1)"), lines().toString());
        assertEquals("expectations met 1 of 2", lines().get(lines().size() - 1));
    }

    @Test
    void badScenarioCommandsExitTwo(@TempDir Path dir) throws IOException {
        assertEquals(2, Main.run(new String[] {"replay", "failback-trap"}, out));
        assertEquals(2, Main.run(new String[] {"run", "failback-trap", "--seed", "x"}, out));
        assertEquals(2, Main.run(new String[] {"run", "../pom"}, out));
        assertEquals(List.of(Main.USAGE, Main.USAGE, Main.USAGE), lines());
        printed.reset();
        assertEquals(2, Main.run(new String[] {"replay", "runtime-reselect-change", "--seed", "42"}, out));
        assertEquals(List.of("no scenario named runtime-reselect-change (run it from the repo root)"), lines());
        printed.reset();
        Path broken = dir.resolve("broken.txt");
        Files.write(broken, List.of("name broken"), StandardCharsets.UTF_8);
        assertEquals(2, Main.runFile(broken, 42, true, out));
        assertEquals(1, lines().size());
        assertTrue(lines().get(0).endsWith("broken.txt line 1: missing directive story"), lines().toString());
    }

    @Test
    void demoPrintsOneLineAndExitsZero() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"demo"}, out);
        String printed = bytes.toString(StandardCharsets.UTF_8).strip();
        assertEquals(0, code);
        assertEquals(Main.DEMO_LINE, printed);
    }

    @Test
    void noArgumentsRunsTheDemo() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {}, out);
        String printed = bytes.toString(StandardCharsets.UTF_8).strip();
        assertEquals(0, code);
        assertEquals(Main.DEMO_LINE, printed);
    }

    @Test
    void countsPrintsTheNumbersBlockAndExitsZero() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"counts"}, out);
        assertEquals(0, code);
        assertEquals(Counts.block(), bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void anUnknownCommandIsBadUsage() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertEquals(2, Main.run(new String[] {"nonsense"}, out));
        assertEquals(Main.USAGE, bytes.toString(StandardCharsets.UTF_8).strip());
    }
}
