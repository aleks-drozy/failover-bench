package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.report.LineCounter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Size limits of spec section 16 and the shared code rules, measured by LineCounter (criterion 14). */
class StructureTest {

    @Test
    void theLimitsAreTheSpecFigures() {
        assertEquals(3700, LineCounter.MAX_TOTAL_LINES);
        assertEquals(120, LineCounter.MAX_LINE_LENGTH);
        assertEquals(200, LineCounter.MAX_CLASS_LINES);
    }

    @Test
    void theSourceTreeIsWithinTheLimits() {
        LineCounter.Totals totals = LineCounter.count(Path.of("").toAbsolutePath());
        assertTrue(totals.files() > 10, "count missed the sources: " + totals.files() + " files");
        assertEquals(List.of(), problems(totals));
    }

    @Test
    void theCapALargeClassAndALongLineAreEachReported(@TempDir Path root) throws IOException {
        List<String> big = new ArrayList<>();
        big.add("class Big {");
        for (int i = 0; i < 3700; i++) {
            big.add("    int f" + i + ";");
        }
        big.add("}");
        String wide = "class Wide { int " + "x".repeat(120) + "; }";
        write(root.resolve("src/main/java/Big.java"), big);
        write(root.resolve("src/main/java/Wide.java"), List.of(wide));
        List<String> expected = List.of("3703 lines in total, cap 3700",
                "src/main/java/Big.java has 3702 lines, limit 200",
                "src/main/java/Wide.java:1 has " + wide.length() + " characters, limit 120");
        assertEquals(expected, problems(LineCounter.count(root)));
    }

    static List<String> problems(LineCounter.Totals totals) {
        List<String> found = new ArrayList<>();
        if (totals.codeLines() > LineCounter.MAX_TOTAL_LINES) {
            found.add(totals.codeLines() + " lines in total, cap " + LineCounter.MAX_TOTAL_LINES);
        }
        for (LineCounter.FileCount file : totals.perFile()) {
            if (file.codeLines() > LineCounter.MAX_CLASS_LINES) {
                found.add(file.path() + " has " + file.codeLines() + " lines, limit " + LineCounter.MAX_CLASS_LINES);
            }
            if (file.longestLine() > LineCounter.MAX_LINE_LENGTH) {
                found.add(file.path() + ":" + file.longestLineNumber() + " has " + file.longestLine()
                        + " characters, limit " + LineCounter.MAX_LINE_LENGTH);
            }
        }
        return found;
    }

    private static void write(Path file, List<String> lines) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}
