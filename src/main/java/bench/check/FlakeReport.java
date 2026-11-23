package bench.check;

import bench.run.Runner;
import java.util.ArrayList;
import java.util.List;

/** The rows of one flakecheck, one per scenario, and how many same-seed runs each scenario had. */
public record FlakeReport(List<FlakeRow> rows, int sameSeedRuns) {

    /** READY when no row is FAILING or FLAKY. */
    public boolean ready() {
        for (FlakeRow row : rows) {
            if (row.status() != FlakeStatus.STABLE) {
                return false;
            }
        }
        return true;
    }

    /**
     * The report as the flakecheck command prints it: what it checks, a line per scenario, then the readiness and
     * the reason and replay command of each row that is not STABLE. The seed sweep was cut (DECISIONS.md), so a
     * scenario with randomness yes gets the same-seed runs only.
     */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add("flakecheck: each scenario run " + sameSeedRuns + " times with seed " + Runner.DEFAULT_SEED + ".");
        lines.add("It guards the harness's own determinism (same seed, same event log).");
        lines.add("It does not detect real-world flakiness, and it runs no seed sweep.");
        for (FlakeRow row : rows) {
            String seeds = row.randomness() ? "randomness yes: same-seed runs only, the seed sweep is not built"
                    : "randomness no: seed-independent";
            lines.add(row.scenario() + " " + row.status() + ", lost min " + row.minLost() + " max " + row.maxLost()
                    + ", " + seeds);
        }
        lines.addAll(readiness());
        return lines;
    }

    /** The readiness line, then the reason and replay command of each row that is not STABLE. */
    public List<String> readiness() {
        List<String> lines = new ArrayList<>();
        lines.add(ready() ? "READINESS READY" : "READINESS NOT READY");
        for (FlakeRow row : rows) {
            if (row.status() != FlakeStatus.STABLE) {
                lines.add(row.scenario() + " " + row.status() + ": " + row.reason() + "; replay: "
                        + row.replayCommand());
            }
        }
        return lines;
    }
}
