package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import bench.scenario.ScenarioParser;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The event-log hash of failback-trap with seed 42, pinned from the first green run. A change to the log format,
 * the model notes or the model's behaviour changes it. Any change to the literal has a line in DECISIONS.md.
 */
class GoldenHashTest {

    static final String FAILBACK_TRAP_SEED_42 = "d6db11d5fcfcdeca9ca783ee568d73951c1d8f2515dbba3a52ab23f778784db0";

    @Test
    void failbackTrapWithSeed42HasThePinnedHash() {
        Path file = Path.of("scenarios", "failback-trap.txt");
        RunResult result = Runner.run(ScenarioParser.parse(file), 42, Runner::bondingGateway);
        assertEquals(FAILBACK_TRAP_SEED_42, result.sha256());
    }
}
