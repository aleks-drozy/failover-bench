package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Replay in one JVM: the same scenario and seed give the same event log, and so the same hash. */
class ReplayDeterminismTest {

    @Test
    void everyShippedScenarioRunTwiceWithSeed42GivesTheSameLog() {
        List<Scenario> scenarios = ScenarioLoader.load(Path.of("scenarios"));
        assertFalse(scenarios.isEmpty(), "no scenario files in scenarios/");
        for (Scenario scenario : scenarios) {
            RunResult first = Runner.run(scenario, 42, Runner::bondingGateway);
            RunResult second = Runner.run(scenario, 42, Runner::bondingGateway);
            assertEquals(first.eventLog(), second.eventLog(), scenario.name());
            assertEquals(first.sha256(), second.sha256(), scenario.name());
        }
    }
}
