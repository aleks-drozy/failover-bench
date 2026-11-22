package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import bench.report.Counts;

class MainTest {

    @Test
    void demoPrintsOneLineAndExitsZero() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"demo"}, out);
        String printed = bytes.toString(StandardCharsets.UTF_8).strip();
        assertEquals(0, code);
        assertEquals(Main.DEMO_LINE, printed);
    }

    @Test
    void noArgumentsRunsTheDemo() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {}, out);
        String printed = bytes.toString(StandardCharsets.UTF_8).strip();
        assertEquals(0, code);
        assertEquals(Main.DEMO_LINE, printed);
    }

    @Test
    void countsPrintsTheNumbersBlockAndExitsZero() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"counts"}, out);
        assertEquals(0, code);
        assertEquals(Counts.block(), bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void anUnknownCommandIsBadUsage() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertEquals(2, Main.run(new String[] {"nonsense"}, out));
        assertEquals(Main.USAGE, bytes.toString(StandardCharsets.UTF_8).strip());
    }
}
