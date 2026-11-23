package bench;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Each README block between its markers equals the output of its command (criterion 12, ground rule 7), and each
 * time the README shows is a figure in evidence/timings.txt.
 */
class ReadmeBlocksTest {

    @ParameterizedTest
    @ValueSource(strings = {"sample headline", "sample table", "counts"})
    void theReadmeBlockEqualsTheCommandOutput(String command) throws IOException {
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        assertEquals(0, Main.run(command.split(" "), new PrintStream(printed, true, UTF_8)));
        String block = block(Files.readString(Path.of("README.md"), UTF_8), command.replace(' ', ':'));
        assertEquals(normalised(printed.toString(UTF_8)), normalised(block), "README block " + command);
    }

    @Test
    void everyTimeInTheReadmeIsAFigureFromTheTimingsEvidence() throws IOException {
        String timings = Files.readString(Path.of("evidence", "timings.txt"), UTF_8);
        Matcher time = Pattern.compile("\\b\\d+\\.\\d+ s\\b").matcher(Files.readString(Path.of("README.md"), UTF_8));
        int found = 0;
        while (time.find()) {
            assertTrue(timings.contains(time.group()), "README time not in evidence/timings.txt: " + time.group());
            found++;
        }
        assertTrue(found >= 2, "the README shows the demo median beside the baseline median");
    }

    @Test
    void aMissingBlockIsCaughtAndLineEndsSlashesAndTheHashAreNormalised() {
        String readme = "<!-- counts:start -->\r\n```text\r\nat src\\a (sha256 0123456789abcdef)\r\n```\r\n"
                + "<!-- counts:end -->\r\n";
        assertEquals("at src/a (sha256 HASH)\n", normalised(block(readme, "counts")));
        assertThrows(AssertionError.class, () -> block(readme, "sample:table"));
    }

    /** The text inside the code fence that sits between the start and end markers of one block. */
    static String block(String readme, String name) {
        String text = readme.replace("\r", "");
        String start = "<!-- " + name + ":start -->\n```text\n";
        int from = text.indexOf(start);
        int to = text.indexOf("```\n<!-- " + name + ":end -->");
        assertTrue(from >= 0 && to > from, "README has no block " + name);
        return text.substring(from + start.length(), to);
    }

    /** Carriage returns dropped, back slashes made forward slashes, and the 16 hex characters of the hash masked. */
    static String normalised(String text) {
        return text.replace("\r", "").replace('\\', '/').replaceAll("sha256 [0-9a-f]{16}\\)", "sha256 HASH)");
    }
}
