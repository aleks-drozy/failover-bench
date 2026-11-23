package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import bench.report.RulesCsv;
import bench.report.SampleOutput;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Every data file path the code or RULES.csv names matches the file's real letter case, so a path that works on
 * Windows also works on a case-sensitive file system (shared code rules, criterion 13).
 */
class FixturePathCaseTest {

    @Test
    void everyNamedDataFilePathMatchesItsRealLetterCase() {
        List<String> paths = new ArrayList<>(List.of("README.md", slashes(RulesCsv.FILE),
                slashes(SampleOutput.SCENARIOS), "scenarios/pending", "scenarios/failback-trap.txt",
                "scenarios/failback-trap-fixed.txt", "src/main/java/bench/Main.java", "tools/JavaCheck.java",
                "src/test/scenarios/wrong-expectation.txt", "src/test/scenarios/tunnel-random-loss.txt"));
        for (List<String> row : RulesCsv.rows(RulesCsv.FILE)) {
            for (String name : row.get(3).split(" ")) {
                paths.add("scenarios/" + name + ".txt");
            }
        }
        assertEquals(paths, paths.stream().map(FixturePathCaseTest::real).toList());
    }

    @Test
    void aPathInTheWrongLetterCaseIsCaught() {
        assertNotEquals("rules/rules.csv", real("rules/rules.csv"));
    }

    /** The path as the file system stores it, relative to the repo root, or "missing" when it cannot be read. */
    static String real(String path) {
        try {
            return slashes(Path.of("").toRealPath().relativize(Path.of(path).toRealPath()));
        } catch (IOException e) {
            return "missing";
        }
    }

    private static String slashes(Path path) {
        return path.toString().replace('\\', '/');
    }
}
