package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The determinism scan of spec section 3 over src/main/java, plus the calls that read a wall clock, the default
 * time zone or the default locale (ground rule 29). It reads plain text, so comments in main code must not name
 * these calls either.
 */
class DeterminismRulesTest {

    static final List<String> BANNED = List.of("System.currentTimeMillis", "System.nanoTime", "Instant.now",
            "LocalDate.now", "LocalDateTime.now", "ZoneId.systemDefault", "Thread.sleep", "new Thread",
            "Math.random", "new Random()", "new HashMap", "new HashSet", ".formatted(", "Clock.system",
            "new Date()", "TimeZone.getDefault", "Locale.getDefault", ".toLowerCase()", ".toUpperCase()");
    static final List<String> FORMAT_CALLS = List.of("String.format(", ".printf(");

    @Test
    void mainSourcesFollowTheRules() throws IOException {
        List<String> checked = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(Path.of("src", "main", "java"))) {
            for (Path file : (Iterable<Path>) walk::iterator) {
                if (file.toString().endsWith(".java")) {
                    String shown = file.toString().replace('\\', '/');
                    checked.add(shown);
                    problems.addAll(problems(shown, Files.readString(file, StandardCharsets.UTF_8)));
                }
            }
        }
        assertTrue(checked.contains("src/main/java/bench/sim/Simulation.java"), "scan missed the sources");
        problems.sort(null);
        assertEquals(List.of(), problems);
    }

    @Test
    void eachBannedCallIsReportedWithItsLine() {
        for (String banned : BANNED) {
            String source = "class A {\n    Object x = " + banned + ";\n}\n";
            assertEquals(List.of("A.java:2 " + banned), problems("A.java", source));
        }
    }

    @Test
    void formatPassesOnlyWhenLocaleRootIsTheFirstArgument() {
        assertEquals(List.of(), problems("A.java", "s = String.format(Locale.ROOT, \"%d\", n);"));
        assertEquals(List.of(), problems("A.java", "s = String.format(\n        Locale.ROOT,\n        \"%d\", n);"));
        assertEquals(List.of(), problems("A.java", "out.printf(Locale.ROOT, \"%d%n\", n);"));
        assertEquals(List.of("A.java:1 String.format( without Locale.ROOT first"),
                problems("A.java", "s = String.format(\"%d\", n);"));
        assertEquals(List.of("A.java:2 String.format( without Locale.ROOT first"),
                problems("A.java", "a();\ns = String.format(\n        \"%s\", Locale.ROOT);"));
        assertEquals(List.of("A.java:1 .printf( without Locale.ROOT first"),
                problems("A.java", "out.printf(\"%d%n\", n);"));
    }

    /** Walks the text one character at a time, counting lines, and checks what starts at each position. */
    static List<String> problems(String file, String text) {
        List<String> found = new ArrayList<>();
        int line = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
            for (String banned : BANNED) {
                if (text.startsWith(banned, i)) {
                    found.add(file + ":" + line + " " + banned);
                }
            }
            for (String call : FORMAT_CALLS) {
                // The first argument may start on the next line, so spaces and line breaks are skipped.
                if (text.startsWith(call, i)
                        && !text.substring(i + call.length()).stripLeading().startsWith("Locale.ROOT")) {
                    found.add(file + ":" + line + " " + call + " without Locale.ROOT first");
                }
            }
        }
        return found;
    }
}
