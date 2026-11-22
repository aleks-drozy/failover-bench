package bench.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Checks rules/RULES.csv. This first part checks the columns the manager writes before the oracle step. The checks
 * that every rule has a scenario and a contrast, and that every scenario names a rule, come with CoverageTable.
 */
class CoverageTest {

    static final String HEADER = "id,howto_ref,statement,scenarios,contrast,status";
    static final List<String> CITED = List.of("option miimon", "option downdelay", "option updelay",
            "option primary", "section 7.3", "section 13.1");

    @Test
    void rulesFileHasOneRowPerRuleInOrderWithReferenceStatementAndStatus() throws IOException {
        List<String> lines = Files.readAllLines(Path.of("rules", "RULES.csv"), StandardCharsets.UTF_8);
        assertEquals(HEADER, lines.get(0));
        assertEquals(19, lines.size(), "a header and rows R01 to R18");
        for (int i = 1; i < lines.size(); i++) {
            String id = String.format(Locale.ROOT, "R%02d", i);
            List<String> fields = fields(lines.get(i));
            assertEquals(6, fields.size(), id + ": " + lines.get(i));
            assertEquals(id, fields.get(0));
            String ref = fields.get(1);
            assertTrue(CITED.stream().anyMatch(ref::startsWith), id + " cites " + ref);
            assertFalse(fields.get(2).isBlank(), id + " has no statement");
            assertTrue(lines.get(i).contains(",\"" + fields.get(2) + "\","), id + " statement is not quoted");
            String status = id.equals("R18") ? "PENDING_HAND_WRITTEN" : "MODELLED";
            assertEquals(status, fields.get(5), id + " status");
        }
    }

    /** Splits one line. A field in double quotes may hold commas; no field holds a double quote. */
    static List<String> fields(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields;
    }
}
