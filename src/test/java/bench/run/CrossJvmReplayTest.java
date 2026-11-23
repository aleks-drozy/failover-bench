package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import bench.scenario.ScenarioParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Replay across JVMs: a second java process started from target/classes prints the same hash as this JVM. The
 * child writes to a file, so a full pipe cannot block it, and gets a small heap. The wait is wide because this
 * machine's speed varies. However the wait ends, a child still running is stopped and waited for, so it cannot
 * outlive the test or hold the temporary folder open.
 */
class CrossJvmReplayTest {

    @Test
    void aSecondJvmPrintsTheSameHashAsThisOne(@TempDir Path dir) throws IOException, InterruptedException {
        Path file = Path.of("scenarios", "failback-trap.txt");
        String expected = "sha256 " + Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway).sha256();
        String java = ProcessHandle.current().info().command()
                .orElseThrow(() -> new AssertionError("this JVM does not report its java command"));
        Path output = dir.resolve("replay.txt");
        ProcessBuilder builder = new ProcessBuilder(java, "-Xmx64m", "-cp", "target/classes", "bench.Main",
                "replay", "failback-trap", "--seed", "42");
        builder.redirectErrorStream(true);
        builder.redirectOutput(output.toFile());
        Process child = builder.start();
        try {
            if (!child.waitFor(180, TimeUnit.SECONDS)) {
                fail("the replay in a second JVM did not finish within 180 seconds, so it was stopped");
            }
        } finally {
            child.destroyForcibly().waitFor(30, TimeUnit.SECONDS);
        }
        List<String> lines = Files.readAllLines(output, StandardCharsets.UTF_8);
        assertEquals(0, child.exitValue(), "the second JVM printed: " + lines);
        assertFalse(lines.isEmpty(), "the second JVM printed nothing");
        assertEquals(expected, lines.get(lines.size() - 1));
    }
}
