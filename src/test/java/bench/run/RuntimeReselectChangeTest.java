package bench.run;

import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.scenario.Scenario;
import bench.scenario.ScenarioParser;
import java.nio.file.Path;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * The slot for rule R18 (ASSUMPTIONS 18): a change of primary_reselect at run time picks the best link at once.
 * Until that choice is written, the model only stores the policy and two of the pending file's expectations fail.
 */
class RuntimeReselectChangeTest {

    @Test
    @Disabled("Left for Alex to write by hand: R18, the runtime change of primary_reselect. "
            + "See the cheat sheet, drill 1.")
    void thePendingScenarioMeetsEveryExpectation() {
        Scenario scenario = ScenarioParser.parse(Path.of("scenarios", "pending", "runtime-reselect-change.txt"));
        RunResult result = Runner.run(scenario, 42, Runner::bondingGateway);
        for (ExpectationResult check : result.results()) {
            assertTrue(check.met(), "expect " + check.expected() + ", but the run shows " + check.actual());
        }
    }
}
