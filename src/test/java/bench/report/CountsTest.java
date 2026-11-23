package bench.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CountsTest {

    @Test
    void blockHasFourAsciiLinesWithTheCountedFigures() throws IOException {
        LineCounter.Totals totals = LineCounter.count(Path.of("").toAbsolutePath());
        String block = Counts.block();
        String[] lines = block.split("\n");
        assertEquals(4, lines.length, block);
        assertTrue(lines[0].startsWith("Java lines "), block);
        assertTrue(lines[0].contains(": " + totals.codeLines() + " in " + totals.files() + " files"), block);
        assertTrue(lines[1].startsWith("Longest line: " + totals.longestLine() + " characters at src/"), block);
        assertTrue(lines[2].startsWith("Largest class: " + totals.largestClass() + " lines in src/"), block);
        // The scenario figures counted here from the raw files, not through the parser that Counts uses.
        int files = 0;
        long expectLines = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(Path.of("scenarios"), "*.txt")) {
            for (Path file : stream) {
                files++;
                expectLines += Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                        .filter(line -> line.startsWith("expect ")).count();
            }
        }
        String scenarios = "Scenario files (pending/ not counted): " + files + " with " + expectLines + " expectations";
        assertEquals(scenarios, lines[3]);
        for (int i = 0; i < block.length(); i++) {
            assertTrue(block.charAt(i) < 128, "non-ASCII character at index " + i);
        }
        assertFalse(block.contains("\\"), block);
        assertFalse(block.contains("\r"), block);
    }
}
