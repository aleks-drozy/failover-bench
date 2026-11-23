package bench.report;

import bench.run.ExpectationResult;
import bench.run.RunResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The scenario table of the demo: one row per run with its rule ids from rules/RULES.csv and its figures. */
public final class ScenarioTable {

    private static final String ROW = "%-23s %-12s %7s %5s %s\n";

    private ScenarioTable() {
    }

    /** Columns: scenario, rule ids, link changes, packets lost, expectations met out of total. */
    public static String format(List<RunResult> results) {
        List<List<String>> rules = RulesCsv.rows(RulesCsv.FILE);
        StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, ROW, "SCENARIO", "RULES", "CHANGES", "LOST",
                "MET"));
        for (RunResult result : results) {
            long met = result.results().stream().filter(ExpectationResult::met).count();
            sb.append(String.format(Locale.ROOT, ROW, result.scenario(), ruleIds(rules, result.scenario()),
                    result.changes().size(), result.lost(), met + " of " + result.results().size()));
        }
        return sb.toString();
    }

    /** The ids of the rows whose scenarios column (names split by spaces) holds this scenario. */
    private static String ruleIds(List<List<String>> rules, String scenario) {
        List<String> ids = new ArrayList<>();
        for (List<String> row : rules) {
            if (List.of(row.get(3).split(" ")).contains(scenario)) {
                ids.add(row.get(0));
            }
        }
        return String.join(" ", ids);
    }
}
