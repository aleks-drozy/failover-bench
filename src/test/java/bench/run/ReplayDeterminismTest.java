package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import bench.scenario.ScenarioParser;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Replay in one JVM: the same scenario and seed give the same event log, and so the same hash. */
class ReplayDeterminismTest {

    private static RunResult run(String name, long seed) {
        return Runner.run(ScenarioParser.parse(Path.of("scenarios", name + ".txt")), seed, Runner::bondingGateway);
    }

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

    /** The seed is not in the log, so only random loss can make two seeds log differently. */
    @Test
    void onlyTheScenarioWithRandomLossDependsOnTheSeed() {
        assertEquals(run("failback-trap", 42).sha256(), run("failback-trap", 7).sha256());
        RunResult seed1 = run("tunnel-random-loss", 1);
        RunResult seed2 = run("tunnel-random-loss", 2);
        assertNotEquals(seed1.sha256(), seed2.sha256());
        assertEquals(seed1.sha256(), run("tunnel-random-loss", 1).sha256());
    }
}
