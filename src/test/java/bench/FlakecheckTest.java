package bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.bond.BondConfig;
import bench.check.FlakeReport;
import bench.check.FlakeRow;
import bench.check.FlakeStatus;
import bench.check.Flakecheck;
import bench.gateway.BondingGateway;
import bench.run.Runner;
import bench.scenario.ScenarioParser;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Flakecheck through Main: same-seed runs of the shipped scenarios, the readiness verdict and the exit codes. */
class FlakecheckTest {

    @Test
    void theShippedScenariosGiveAStableLineEachThenReadyAndExitZero() {
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(printed, true, StandardCharsets.UTF_8);
        assertEquals(0, Main.run(new String[] {"flakecheck"}, out));
        List<String> lines = printed.toString(StandardCharsets.UTF_8).lines().toList();
        assertEquals("flakecheck: each scenario run 3 times with seed 42.", lines.get(0));
        assertTrue(lines.get(1).contains("guards the harness's own determinism (same seed, same event log)"));
        assertTrue(lines.get(2).contains("does not detect real-world flakiness"));
        assertEquals(lines.size() - 4L, lines.stream().filter(line -> line.contains(" STABLE, lost min ")).count());
        assertTrue(lines.contains("failback-trap STABLE, lost min 28 max 28, randomness no: seed-independent"));
        assertEquals("READINESS READY", lines.get(lines.size() - 1));
        assertFalse(Main.USAGE.contains("coverage") || Main.USAGE.contains("--seeds"), Main.USAGE);
        assertEquals(2, Main.run(new String[] {"flakecheck", "--runs", "1"}, out));
        assertEquals(2, Main.run(new String[] {"flakecheck", "--seeds", "50"}, out));
    }

    @Test
    void aReportHoldingAFailingRowIsNotReadyAndGivesItsReasonAndReplayCommand() {
        FlakeRow stable = new FlakeRow("a", false, FlakeStatus.STABLE, "", "demo replay a --seed 42", 5, 5);
        FlakeRow failing = new FlakeRow("b", true, FlakeStatus.FAILING, "why", "demo replay b --seed 42", 0, 9);
        FlakeReport report = new FlakeReport(List.of(stable, failing), 3);
        assertFalse(report.ready());
        List<String> lines = report.lines();
        String seeds = "randomness yes: same-seed runs only, the seed sweep is not built";
        assertEquals("b FAILING, lost min 0 max 9, " + seeds, lines.get(4));
        assertEquals(List.of("READINESS NOT READY", "b FAILING: why; replay: demo replay b --seed 42"),
                lines.subList(5, lines.size()));
    }

    /**
     * An unstable gateway double, not a planted defect: every second gateway it makes polls every miimon + 1 ms, so
     * the same seed gives a different event log, which flakecheck must report as FLAKY with exit code 1.
     */
    @Test
    void anUnstableGatewayDoubleGivesFlakyRowsNotReadyAndExitOne() {
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        int[] made = {0};
        assertEquals(1, Main.flakecheck(new String[] {"flakecheck"}, scenario -> {
            BondConfig c = scenario.config();
            int late = made[0]++ % 2;
            BondConfig unstable = new BondConfig(c.miimonMs() + late, c.updelayMs(), c.downdelayMs(), c.primary(),
                    c.reselect());
            return new BondingGateway(unstable, scenario.links());
        }, new PrintStream(printed, true, StandardCharsets.UTF_8)));
        String shown = printed.toString(StandardCharsets.UTF_8);
        String replay = "; replay: demo replay failback-trap --seed 42";
        assertTrue(shown.contains("\nfailback-trap FLAKY: " + Flakecheck.DETERMINISM_BUG + replay), shown);
        assertTrue(shown.contains("\nREADINESS NOT READY"), shown);
    }

    @Test
    void theTestOnlyWrongExpectationScenarioIsFailing() {
        Path wrong = Path.of("src", "test", "scenarios", "wrong-expectation.txt");
        FlakeReport report = Flakecheck.run(List.of(ScenarioParser.parse(wrong)), 3, Runner::bondingGateway);
        assertEquals(FlakeStatus.FAILING, report.rows().get(0).status());
        assertFalse(report.ready());
    }
}
