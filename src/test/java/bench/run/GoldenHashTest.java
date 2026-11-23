package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import bench.scenario.ScenarioParser;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Event-log hashes pinned from a green run: failback-trap with seed 42, and the test-only tunnel-random-loss file
 * with seed 42, the one run whose log depends on the seed. A change to the log format, the model notes or the
 * model's behaviour changes them. Any change to a literal has a line in DECISIONS.md.
 */
class GoldenHashTest {

    static final String FAILBACK_TRAP_SEED_42 = "cafd24d02feab2e5ab4295ced466a4415c4d7f06ac962a610c263c9aa41668b4";
    static final String TUNNEL_RANDOM_LOSS_SEED_42 = "2e9fdd89d0da4c4df2e13432341a467d7e72de748e52bf7b286a29615ed7e331";
    static final Path TUNNEL_RANDOM_LOSS = Path.of("src", "test", "scenarios", "tunnel-random-loss.txt");

    @Test
    void failbackTrapWithSeed42HasThePinnedHash() {
        Path file = Path.of("scenarios", "failback-trap.txt");
        RunResult result = Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway);
        assertEquals(FAILBACK_TRAP_SEED_42, result.sha256());
    }

    @Test
    void theRandomLossScenarioWithSeed42HasThePinnedHash() {
        RunResult result = Runner.run(ScenarioParser.parse(TUNNEL_RANDOM_LOSS), 42, Runner::bondingGateway);
        assertEquals(TUNNEL_RANDOM_LOSS_SEED_42, result.sha256());
    }
}
