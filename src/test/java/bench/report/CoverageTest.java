package bench.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Checks rules/RULES.csv through RulesCsv: the columns the manager wrote, and the oracle step's coverage. */
class CoverageTest {

    static final String HEADER = "id,howto_ref,statement,scenarios,contrast,status";
    static final List<String> CITED = List.of("option miimon", "option downdelay", "option updelay",
            "option primary", "section 7.3", "section 13.1");

    private final List<List<String>> rows = RulesCsv.rows(RulesCsv.FILE);

    @Test
    void rulesFileHasOneRowPerRuleInOrderWithReferenceStatementAndStatus() throws IOException {
        List<String> lines = Files.readAllLines(RulesCsv.FILE, StandardCharsets.UTF_8);
        assertEquals(HEADER, lines.get(0));
        assertEquals(18, rows.size(), "rows R01 to R18");
        for (int i = 0; i < rows.size(); i++) {
            String id = String.format(Locale.ROOT, "R%02d", i + 1);
            List<String> fields = rows.get(i);
            assertEquals(6, fields.size(), id + ": " + lines.get(i + 1));
            assertEquals(id, fields.get(0));
            assertTrue(CITED.stream().anyMatch(fields.get(1)::startsWith), id + " cites " + fields.get(1));
            assertFalse(fields.get(2).isBlank(), id + " has no statement");
            assertTrue(lines.get(i + 1).contains(",\"" + fields.get(2) + "\","), id + " statement is not quoted");
            assertEquals(id.equals("R18") ? "PENDING_HAND_WRITTEN" : "MODELLED", fields.get(5), id + " status");
        }
    }

    /**
     * Every rule names at least one scenario file that exists and has a contrast (R18 too, with its file in
     * scenarios/pending/ and no other rule's there), and every shipped scenario is named by a rule. The files a
     * rule names must exist in scenarios/, so the folder cannot be empty when this passes.
     */
    @Test
    void everyRuleNamesExistingScenariosWithAContrastAndEveryShippedScenarioIsNamed() {
        List<String> named = new ArrayList<>();
        for (List<String> row : rows) {
            String id = row.get(0);
            assertFalse(row.get(3).isBlank(), id + " names no scenario");
            assertFalse(row.get(4).isBlank(), id + " has no contrast");
            for (String name : row.get(3).split(" ")) {
                assertEquals(id.equals("R18"), name.startsWith("pending/"), id + " names " + name);
                assertTrue(Files.isRegularFile(Path.of("scenarios", name + ".txt")), id + " names missing " + name);
                named.add(name);
            }
        }
        for (Scenario scenario : ScenarioLoader.load(Path.of("scenarios"))) {
            assertTrue(named.contains(scenario.name()), scenario.name() + " is named by no rule in RULES.csv");
        }
    }
}
