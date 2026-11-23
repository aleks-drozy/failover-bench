package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import bench.scenario.ScenarioParser;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Replay in one JVM: the same scenario and seed give the same event log, and so the same hash. Every shipped
 * scenario has randomness no, so the test-only tunnel-random-loss file is added: it is the one run where the seed
 * reaches the random loss draws, and its log must change with the seed.
 */
class ReplayDeterminismTest {

    @Test
    void everyShippedScenarioAndTheRandomLossOneRunTwiceWithSeed42GiveTheSameLog() {
        List<Scenario> scenarios = new ArrayList<>(ScenarioLoader.load(Path.of("scenarios")));
        assertFalse(scenarios.isEmpty(), "no scenario files in scenarios/");
        scenarios.add(ScenarioParser.parse(GoldenHashTest.TUNNEL_RANDOM_LOSS));
        for (Scenario scenario : scenarios) {
            RunResult first = Runner.run(scenario, 42, Runner::bondingGateway);
            RunResult second = Runner.run(scenario, 42, Runner::bondingGateway);
            assertEquals(first.eventLog(), second.eventLog(), scenario.name());
            assertEquals(first.sha256(), second.sha256(), scenario.name());
        }
    }

    @Test
    void theRandomLossScenarioLogsDifferentlyWithAnotherSeed() {
        Scenario tunnel = ScenarioParser.parse(GoldenHashTest.TUNNEL_RANDOM_LOSS);
        String seed1 = Runner.run(tunnel, 1, Runner::bondingGateway).sha256();
        assertNotEquals(seed1, Runner.run(tunnel, 2, Runner::bondingGateway).sha256());
    }
}
