package bench.run;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Every expectation of every shipped scenario (the files directly in scenarios/, so not pending/) as one named
 * test, seed 42. A new scenario file adds tests with no Java change. The expected values were written by a
 * separate agent from the HOWTO and the model choices, in a folder without the code, and are never edited here.
 */
class ScenarioFactoryTest {

    @TestFactory
    List<DynamicTest> everyExpectationOfEveryShippedScenario() {
        List<Scenario> scenarios = ScenarioLoader.load(Path.of("scenarios"));
        assertFalse(scenarios.isEmpty(), "no scenario files in scenarios/");
        List<DynamicTest> tests = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            RunResult result = Runner.run(scenario, 42, Runner::bondingGateway);
            for (ExpectationResult check : result.results()) {
                String name = scenario.name() + ": expect " + check.expected();
                String failure = name + ", but the run shows " + check.actual();
                tests.add(DynamicTest.dynamicTest(name, () -> assertTrue(check.met(), failure)));
            }
        }
        return tests;
    }
}
