package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Source, docs, scripts and data files hold no byte at or above 128 (shared code rules). */
class AsciiSourceTest {

    private static final List<String> TYPES = List.of(".java", ".md", ".yml", ".cmd", ".sh", ".py", ".properties",
            ".csv", ".txt", ".xml");
    private static final List<String> SKIPPED_FOLDERS = List.of(".git", "target");

    @Test
    void everyTextFileIsAscii() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        List<String> checked = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Path file : textFiles(root)) {
            String shown = root.relativize(file).toString().replace('\\', '/');
            checked.add(shown);
            byte[] bytes = Files.readAllBytes(file);
            int line = 1;
            for (byte b : bytes) {
                if (b < 0) {
                    problems.add(shown + ":" + line);
                    break;
                }
                if (b == '\n') {
                    line++;
                }
            }
        }
        assertTrue(checked.contains("ASSUMPTIONS.md"), "walk did not reach the repo root: " + root);
        assertTrue(checked.contains("SCENARIO_FORMAT.md"), "walk did not reach the repo root: " + root);
        assertTrue(checked.contains("rules/RULES.csv"), "walk did not reach the rules folder");
        assertEquals(List.of(), problems, "files with a byte at or above 128 (first such line shown)");
    }

    private static List<Path> textFiles(Path root) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                Path name = dir.getFileName();
                boolean skip = name != null && SKIPPED_FOLDERS.contains(name.toString());
                return skip ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = file.getFileName().toString();
                for (String type : TYPES) {
                    if (name.endsWith(type)) {
                        files.add(file);
                        break;
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        files.sort(null);
        return files;
    }
}
