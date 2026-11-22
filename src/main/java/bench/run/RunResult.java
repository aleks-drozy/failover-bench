package bench.run;

import bench.traffic.LossRun;
import java.util.List;

/**
 * Everything one run of one scenario showed. The event log and its hash do not hold the seed, so a scenario with
 * randomness no logs the same lines for every seed.
 */
public record RunResult(String scenario, long seed, List<String> eventLog, String sha256, int sent, int delivered,
        int lost, List<ChangeEvent> changes, List<LossRun> lossRuns, long longestOutageMs,
        List<ExpectationResult> results) {

    /** True when every expectation of the scenario was met. */
    public boolean allMet() {
        for (ExpectationResult result : results) {
            if (!result.met()) {
                return false;
            }
        }
        return true;
    }
}
