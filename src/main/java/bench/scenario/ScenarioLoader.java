package bench.scenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Loads the shipped scenarios: every .txt file directly in one folder (so none from pending/), by file name. */
public final class ScenarioLoader {

    private ScenarioLoader() {
    }

    /** Parses each file in file name order. Throws ScenarioException for the first file with a problem. */
    public static List<Scenario> load(Path folder) {
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, "*.txt")) {
            for (Path file : stream) {
                if (Files.isRegularFile(file)) {
                    files.add(file);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        files.sort(Comparator.comparing(file -> file.getFileName().toString()));
        List<Scenario> scenarios = new ArrayList<>();
        for (Path file : files) {
            scenarios.add(ScenarioParser.parse(file));
        }
        return scenarios;
    }
}
