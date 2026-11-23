package bench.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.bond.BondConfig;
import bench.bond.Reselect;
import bench.gateway.Injection;
import bench.link.Duplex;
import bench.link.LinkSpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScenarioParserTest {

    /** A valid file. Each malformed case replaces one of its lines; line 12 is spare for added lines. */
    static final List<String> BASE = List.of(
            "name base",
            "story A train leaves the depot and the wired uplink loses its cable.",
            "duration 1000",
            "randomness yes",
            "option miimon 100",
            "link eth0 speed 1000 duplex full label wired uplink",
            "link cell0 speed 50 duplex full",
            "at 100 carrier-down eth0",
            "at 200 loss cell0 10",
            "expect active cell0 at 200",
            "expect lost at-most 5",
            "# spare line");

    @TempDir
    Path dir;

    /**
     * Every directive, in a mixed order: links come out in declaration order, and injections in file order, also
     * when two share a millisecond or a later line has an earlier time.
     */
    @Test
    void readsAFileWithEveryDirectiveInAnyOrder() throws IOException {
        Path file = write("pending", "full", """
                # set primary_reselect is allowed here because the folder is named pending

                expect active eth0 at 1000
                name full
                link eth0 speed 1000 duplex full carrier down label wired uplink
                at 600 loss cell1 25
                story A train runs from the depot with three uplinks.
                duration 5000
                  link cell1   speed 50 duplex full label cellular  modem 2
                randomness yes
                option miimon 50
                at 100 carrier-up eth0 warmup 300
                option updelay 120
                option downdelay 75
                option primary eth0
                option primary_reselect better
                probe every 20
                link cell0 speed 50 duplex half carrier up
                at 100 carrier-down cell0
                at 300 carrier-up cell0
                at 400 silent cell1 on
                at 400 silent cell1 off
                at 700 set primary_reselect failure
                expect active none at 0
                expect changes 3
                expect lost at-most 40
                expect no-change between 1000 5000
                """);
        Scenario s = ScenarioParser.parse(file);
        assertEquals("full", s.name());
        assertEquals("A train runs from the depot with three uplinks.", s.story());
        assertEquals(5000, s.durationMs());
        assertTrue(s.randomness());
        assertEquals(new BondConfig(50, 120, 75, "eth0", Reselect.BETTER), s.config());
        assertEquals(20, s.probeEveryMs());
        assertEquals(List.of(
                new LinkSpec("eth0", 1000, Duplex.FULL, false, "wired uplink"),
                new LinkSpec("cell1", 50, Duplex.FULL, true, "cellular modem 2"),
                new LinkSpec("cell0", 50, Duplex.HALF, true, "cell0")), s.links());
        assertEquals(List.of(
                new TimedInjection(600, 0, new Injection.Loss("cell1", 25)),
                new TimedInjection(100, 1, new Injection.CarrierUp("eth0", 300)),
                new TimedInjection(100, 2, new Injection.CarrierDown("cell0")),
                new TimedInjection(300, 3, new Injection.CarrierUp("cell0", 0)),
                new TimedInjection(400, 4, new Injection.Silent("cell1", true)),
                new TimedInjection(400, 5, new Injection.Silent("cell1", false)),
                new TimedInjection(700, 6, new Injection.SetReselect(Reselect.FAILURE))), s.injections());
        assertEquals(List.of(
                new Expectation.ActiveAt("eth0", 1000),
                new Expectation.ActiveAt(null, 0),
                new Expectation.Changes(3),
                new Expectation.LostAtMost(40),
                new Expectation.NoChangeBetween(1000, 5000)), s.expectations());
        assertEquals(file, s.file());
    }

    @Test
    void appliesTheDefaultsAndIgnoresCarriageReturns() throws IOException {
        String text = String.join("\r\n", "name plain", "story A short run.", "duration 300", "randomness no",
                "link eth0 speed 1000 duplex full", "link cell0 speed 50 duplex full", "expect lost 0") + "\r\n";
        Scenario s = ScenarioParser.parse(write("", "plain", text));
        assertFalse(s.randomness());
        assertEquals(new BondConfig(100, 0, 0, null, Reselect.ALWAYS), s.config());
        assertEquals(10, s.probeEveryMs());
        assertEquals(new LinkSpec("eth0", 1000, Duplex.FULL, true, "eth0"), s.links().get(0));
        assertEquals(List.of(), s.injections());
        assertEquals(List.of(new Expectation.LostExactly(0)), s.expectations());
    }

    /**
     * The first nine rows are the problems listed in build spec section 5.3; the rest cover the format's table. The
     * printable ASCII row holds a real tab character, from the text block's escape.
     */
    @ParameterizedTest(name = "line {0} as \"{1}\": line {2}, {3}")
    @CsvSource(delimiter = '|', textBlock = """
            12 | wait 100                           | 12 | unknown directive wait
            3  | # duration left out                | 12 | missing directive duration
            8  | at 100 carrier-down cell1          | 8  | link cell1 is not declared
            10 | expect active cell0 at 1001        | 10 | time 1001 is after duration 1000
            3  | duration 1.5                       | 3  | not a whole number: 1.5
            4  | randomness no                      | 9  | loss needs randomness yes
            11 | expect lost 5                      | 11 | expect lost 5 needs randomness no
            12 | at 100 set primary_reselect better | 12 | set primary_reselect is only allowed in scenarios/pending/
            1  | name other                         | 1  | name other does not match the file name base
            12 | option colour blue                 | 12 | unknown option colour
            12 | link cell1 speed 50                | 12 | malformed link line
            12 | option miimon 50                   | 12 | duplicate directive option miimon
            12 | link cell0 speed 50 duplex full    | 12 | link cell0 declared twice
            12 | link none speed 50 duplex full     | 12 | link name none is reserved
            4  | randomness maybe                   | 4  | maybe is not one of: yes no
            12 | probe every 0                      | 12 | probe every must be above 0
            9  | at 200 loss cell0 101              | 9  | loss percent must be 0 to 100
            12 | expect no-change between 500 500   | 12 | no-change between needs the first time before the second
            9  | at 200 silent cell0 on             | 4  | randomness yes needs a loss line
            6  | link eth0\tspeed 1000 duplex full   | 6  | only printable ASCII characters are allowed
            3  | duration 100001                    | 3  | duration must be at most 100000
            """)
    void reportsEachProblemWithFileLineAndMessage(int changed, String text, int line, String message)
            throws IOException {
        List<String> lines = new ArrayList<>(BASE);
        lines.set(changed - 1, text);
        assertProblem(write("", "base", String.join("\n", lines) + "\n"), line, message);
    }

    /** Happy paths at the edges of each directive, one line of the valid file changed at a time. */
    @ParameterizedTest(name = "line {0} as \"{1}\" reads as {2}")
    @CsvSource(delimiter = '|', textBlock = """
            5  | option miimon 0                              | miimonMs=0
            12 | option updelay 250                           | updelayMs=250
            12 | link cell1 speed 10 duplex half carrier down | duplex=HALF, carrierAtStart=false, label=cell1
            9  | at 0 loss cell0 0                            | =0, fileOrder=1, injection=Loss[link=cell0, percent=0.0]
            12 | at 1000 carrier-up eth0 warmup 300           | CarrierUp[link=eth0, warmupMs=300]
            12 | expect active none at 0                      | ActiveAt[link=null, timeMs=0]
            """)
    void readsEachDirectiveAtItsEdges(int changed, String text, String shown) throws IOException {
        List<String> lines = new ArrayList<>(BASE);
        lines.set(changed - 1, text);
        String scenario = ScenarioParser.parse(write("", "base", String.join("\n", lines) + "\n")).toString();
        assertTrue(scenario.contains(shown), scenario);
    }

    @Test
    void reportsWholeFileProblemsAtTheLastLineOrLineZeroForAnEmptyFile() throws IOException {
        assertProblem(write("", "empty", ""), 0, "missing directive name");
        Path latin1 = dir.resolve("latin1.txt");
        Files.write(latin1, new byte[] {'n', 'a', 'm', 'e', ' ', (byte) 0xE9, '\n'});
        assertProblem(latin1, 0, "cannot read the file as UTF-8 text");
        assertProblem(write("", "base", String.join("\n", BASE.subList(0, 9)) + "\n"), 9,
                "missing directive expect");
        assertProblem(write("", "base", String.join("\n", BASE.subList(0, 6)) + "\nexpect changes 0\n"), 7,
                "need 2 or 3 links, found 1");
    }

    private void assertProblem(Path file, int line, String message) {
        ScenarioException e = assertThrows(ScenarioException.class, () -> ScenarioParser.parse(file));
        String shown = file.toString().replace('\\', '/');
        assertEquals(shown, e.file());
        assertEquals(line, e.line());
        assertEquals(message, e.problem());
        assertEquals("scenario " + shown + " line " + line + ": " + message, e.getMessage());
    }

    private Path write(String folder, String name, String text) throws IOException {
        Path parent = dir.resolve(folder);
        Files.createDirectories(parent);
        Path file = parent.resolve(name + ".txt");
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }
}
