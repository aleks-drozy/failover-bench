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
 * The determinism scan of spec section 3 over src/main/java and tools/, plus the calls that read a wall clock, the
 * default time zone, the default locale or the environment (ground rule 29), the collections and calls whose order
 * or result changes from one JVM start to the next (Set.of and Map.of iterate in an order salted per JVM start),
 * threads, and the network (spec section 3, no network). A seeded java.util.Random is made only in Simulation, once
 * per run. The scan reads plain text, so comments in main code must not name these calls either.
 */
class DeterminismRulesTest {

    static final List<String> BANNED = List.of("System.currentTimeMillis", "System.nanoTime", "Instant.now",
            "LocalDate.now", "LocalDateTime.now", "ZoneId.systemDefault", "Thread.sleep", "new Thread",
            "Math.random", "new Random()", "new HashMap", "new HashSet", ".formatted(", "Clock.system",
            "new Date()", "TimeZone.getDefault", "Locale.getDefault", ".toLowerCase()", ".toUpperCase()",
            "Set.of(", "Set.copyOf(", "Map.of(", "Map.ofEntries(", "Map.copyOf(", "Collectors.toSet",
            "Collectors.toMap", "Collectors.groupingBy", "HashMap::new", "HashSet::new", "new Hashtable",
            "new ConcurrentHashMap", "new IdentityHashMap", "new WeakHashMap", "identityHashCode", "parallel",
            "Executors.", "Async(", "new Timer", "ThreadLocalRandom", "SecureRandom", "UUID.", "ZonedDateTime.now",
            "OffsetDateTime.now", "LocalTime.now",
            "Year.now", "Calendar.", "GregorianCalendar", "SimpleDateFormat", "DateTimeFormatter.ofPattern",
            "NumberFormat.", "new Formatter(", "new Scanner(", "MessageFormat", "Collator.", "System.getProperty",
            "System.getenv", "java.net.", "HttpClient", "Socket", "URL(", "URI.create");
    static final List<String> FORMAT_CALLS = List.of("String.format(", ".printf(", "out.format(", "err.format(");
    static final String SIMULATION = "bench/sim/Simulation.java";

    @Test
    void mainSourcesFollowTheRules() throws IOException {
        List<String> checked = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Path root : List.of(Path.of("src", "main", "java"), Path.of("tools"))) {
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path file : (Iterable<Path>) walk::iterator) {
                    if (file.toString().endsWith(".java")) {
                        String shown = file.toString().replace('\\', '/');
                        checked.add(shown);
                        problems.addAll(problems(shown, Files.readString(file, StandardCharsets.UTF_8)));
                    }
                }
            }
        }
        assertTrue(checked.contains("src/main/java/" + SIMULATION), "scan missed the sources");
        assertTrue(checked.contains("tools/JavaCheck.java"), "scan missed tools/");
        problems.sort(null);
        assertEquals(List.of(), problems);
    }

    @Test
    void eachBannedCallIsReportedWithItsLine() {
        for (String banned : BANNED) {
            String source = "class A {\n    Object x = " + banned + ";\n}\n";
            assertEquals(List.of("A.java:2 " + banned), problems("A.java", source));
        }
        String seeded = "r = new Random(seed);";
        assertEquals(List.of("A.java:1 new Random( outside " + SIMULATION), problems("A.java", seeded));
        assertEquals(List.of(), problems("src/main/java/" + SIMULATION, seeded));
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
        assertEquals(List.of("A.java:1 out.format( without Locale.ROOT first"),
                problems("A.java", "out.format(\"%d\", n);"));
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
            boolean seeded = text.startsWith("new Random(", i) && !text.startsWith("new Random()", i);
            if (seeded && !file.endsWith(SIMULATION)) {
                found.add(file + ":" + line + " new Random( outside " + SIMULATION);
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
