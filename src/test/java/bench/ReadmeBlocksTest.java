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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Each README block between its markers equals the output of its command (criterion 12, ground rule 7). */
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
