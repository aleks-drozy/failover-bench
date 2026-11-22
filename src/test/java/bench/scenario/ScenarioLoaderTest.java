package bench.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.bond.Reselect;
import bench.gateway.Injection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScenarioLoaderTest {

    @TempDir
    Path dir;

    @Test
    void loadsTheFilesOutsidePendingSortedByFileName() throws IOException {
        write(dir, "b-second");
        write(dir, "a-first");
        write(Files.createDirectories(dir.resolve("pending")), "c-pending");
        Files.writeString(dir.resolve("notes.md"), "not a scenario", StandardCharsets.UTF_8);
        assertEquals(List.of("a-first", "b-second"), ScenarioLoader.load(dir).stream().map(Scenario::name).toList());
    }

    @Test
    void aFileWithAProblemStopsTheLoad() throws IOException {
        write(dir, "a-first");
        Files.writeString(dir.resolve("b-broken.txt"), "name b-broken\n", StandardCharsets.UTF_8);
        ScenarioException e = assertThrows(ScenarioException.class, () -> ScenarioLoader.load(dir));
        assertTrue(e.file().endsWith("/b-broken.txt"), e.file());
        assertEquals("missing directive story", e.problem());
    }

    /**
     * The oracle's files: each "at" and "expect" line becomes one object, and the files come out sorted by file
     * name, where "-" sorts before ".", so failback-trap-fixed.txt comes before failback-trap.txt.
     */
    @Test
    void everyShippedScenarioParses() throws IOException {
        List<Scenario> shipped = ScenarioLoader.load(Path.of("scenarios"));
        assertFalse(shipped.isEmpty());
        String previous = "";
        for (Scenario s : shipped) {
            String fileName = s.file().getFileName().toString();
            assertTrue(fileName.compareTo(previous) > 0, fileName + " comes after " + previous);
            assertEquals(s.name() + ".txt", fileName);
            List<String> lines = Files.readAllLines(s.file(), StandardCharsets.UTF_8);
            assertEquals(lines.stream().filter(l -> l.startsWith("at ")).count(), s.injections().size(), s.name());
            assertEquals(lines.stream().filter(l -> l.startsWith("expect ")).count(), s.expectations().size());
            previous = fileName;
        }
        Scenario pending = ScenarioParser.parse(Path.of("scenarios", "pending", "runtime-reselect-change.txt"));
        assertEquals(new Injection.SetReselect(Reselect.ALWAYS), pending.injections().get(2).injection());
    }

    /** Writes the parser test's valid base file under the given scenario name. */
    private static void write(Path folder, String name) throws IOException {
        String text = String.join("\n", ScenarioParserTest.BASE).replace("name base", "name " + name) + "\n";
        Files.writeString(folder.resolve(name + ".txt"), text, StandardCharsets.UTF_8);
    }
}
