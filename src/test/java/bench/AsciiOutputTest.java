package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Console output is ASCII only (shared code rules): no byte at or above 128 once encoded UTF-8. */
class AsciiOutputTest {

    @ParameterizedTest
    @ValueSource(strings = {"demo", "sample headline", "sample table", "counts"})
    void theCommandPrintsOnlyAscii(String command) {
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(printed, true, StandardCharsets.UTF_8);
        assertEquals(0, Main.run(command.split(" "), out));
        byte[] bytes = printed.toByteArray();
        assertTrue(bytes.length > 0, command + " printed nothing");
        for (int i = 0; i < bytes.length; i++) {
            assertTrue(bytes[i] >= 0, command + ": byte at or above 128 at index " + i);
        }
    }
}
