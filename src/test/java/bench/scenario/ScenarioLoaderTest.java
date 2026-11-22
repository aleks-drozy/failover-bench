package bench.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /** Writes the parser test's valid base file under the given scenario name. */
    private static void write(Path folder, String name) throws IOException {
        String text = String.join("\n", ScenarioParserTest.BASE).replace("name base", "name " + name) + "\n";
        Files.writeString(folder.resolve(name + ".txt"), text, StandardCharsets.UTF_8);
    }
}
