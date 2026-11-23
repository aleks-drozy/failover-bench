package bench.check;

import bench.gateway.Gateway;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.Scenario;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Runs each scenario several times with seed 42 and compares the event-log hashes. This guards the harness's own
 * determinism; it does not detect real-world flakiness. The seed sweep of spec section 6 was cut (DECISIONS.md).
 */
public final class Flakecheck {

    /** Same-seed runs per scenario when the command names none, as in the demo. */
    public static final int DEFAULT_RUNS = 3;
    public static final String DETERMINISM_BUG = "same seed, different event log: a determinism bug";

    private Flakecheck() {
    }

    /** One row per scenario, in the order given. Each scenario runs sameSeedRuns times, at least once. */
    public static FlakeReport run(List<Scenario> scenarios, int sameSeedRuns, Function<Scenario, Gateway> gateways) {
        List<FlakeRow> rows = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            rows.add(check(scenario, sameSeedRuns, gateways));
        }
        return new FlakeReport(List.copyOf(rows), sameSeedRuns);
    }

    /**
     * FLAKY if a later run's hash differs from the first run's. Otherwise FAILING if the first run missed an
     * expectation: with the same event log, every run has the same results.
     */
    private static FlakeRow check(Scenario scenario, int runs, Function<Scenario, Gateway> gateways) {
        RunResult first = Runner.run(scenario, Runner.DEFAULT_SEED, gateways);
        FlakeStatus status = first.allMet() ? FlakeStatus.STABLE : FlakeStatus.FAILING;
        String reason = first.allMet() ? "" : "an expectation is not met (demo run " + scenario.name() + " lists it)";
        int minLost = first.lost();
        int maxLost = first.lost();
        for (int i = 1; i < runs; i++) {
            RunResult again = Runner.run(scenario, Runner.DEFAULT_SEED, gateways);
            if (!again.sha256().equals(first.sha256())) {
                status = FlakeStatus.FLAKY;
                reason = DETERMINISM_BUG;
            }
            minLost = Math.min(minLost, again.lost());
            maxLost = Math.max(maxLost, again.lost());
        }
        String replay = "demo replay " + scenario.name() + " --seed " + Runner.DEFAULT_SEED;
        return new FlakeRow(scenario.name(), scenario.randomness(), status, reason, replay, minLost, maxLost);
    }
}
