package bench.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads rules/RULES.csv (columns id, howto_ref, statement, scenarios, contrast, status) as lists of fields. */
public final class RulesCsv {

    public static final Path FILE = Path.of("rules", "RULES.csv");

    private RulesCsv() {
    }

    /** Every row after the header line, in file order, each split into its fields. */
    public static List<List<String>> rows(Path file) {
        List<List<String>> rows = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                rows.add(fields(line));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return rows.subList(1, rows.size());
    }

    /** Splits one line at each comma outside double quotes, then drops the quotes. No field holds a quote. */
    static List<String> fields(String line) {
        List<String> fields = new ArrayList<>();
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i <= line.length(); i++) {
            if (i == line.length() || (line.charAt(i) == ',' && !quoted)) {
                fields.add(line.substring(start, i).replace("\"", ""));
                start = i + 1;
            } else if (line.charAt(i) == '"') {
                quoted = !quoted;
            }
        }
        return fields;
    }
}
