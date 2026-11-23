package bench.run;

import bench.traffic.LossRun;
import java.util.List;

/**
 * Everything one run of one scenario showed. firstActive is the gateway's first choice at t=0 (null for none),
 * before any change. The event log and its hash do not hold the seed, so a scenario with randomness no logs the
 * same lines for every seed.
 */
public record RunResult(String scenario, long seed, List<String> eventLog, String sha256, int sent, int delivered,
        int lost, String firstActive, List<ChangeEvent> changes, List<LossRun> lossRuns,
        List<ExpectationResult> results) {

    /** How many expectations of the scenario were met. */
    public int metCount() {
        int met = 0;
        for (ExpectationResult result : results) {
            met += result.met() ? 1 : 0;
        }
        return met;
    }

    /** True when every expectation of the scenario was met. */
    public boolean allMet() {
        return metCount() == results.size();
    }
}
