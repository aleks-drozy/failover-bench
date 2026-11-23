package bench.report;

import bench.check.FlakeReport;
import bench.check.FlakeRow;
import bench.check.FlakeStatus;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.Scenario;
import bench.scenario.ScenarioLoader;
import bench.scenario.ScenarioParser;
import bench.traffic.LossRun;
import bench.traffic.PacketOutcome;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The demo text (spec section 10) and the README blocks. Every figure comes from a run made when it is called. */
public final class SampleOutput {

    public static final String HEADER = "FAILOVER BENCH | a model of the documented Linux bonding active-backup rules,"
            + " not tested against a Linux kernel | virtual time, nothing leaves this machine";
    public static final Path SCENARIOS = Path.of("scenarios");

    private SampleOutput() {
    }

    /** Demo parts 2 to 4: the failback-trap story and timeline, the contrast line and the replay line. */
    public static String headline() {
        Scenario trap = ScenarioParser.parse(SCENARIOS.resolve("failback-trap.txt"));
        Scenario fixed = ScenarioParser.parse(SCENARIOS.resolve("failback-trap-fixed.txt"));
        RunResult trapRun = Runner.run(trap, Runner.DEFAULT_SEED, Runner::bondingGateway);
        RunResult fixedRun = Runner.run(fixed, Runner.DEFAULT_SEED, Runner::bondingGateway);
        String contrast = String.format(Locale.ROOT, "  lost to the trap: %d with up delay %d ms, %d with up delay %d"
                + " ms   (whole run: %d and %d)\n", notPassing(trapRun), trap.config().updelayMs(),
                notPassing(fixedRun), fixed.config().updelayMs(), trapRun.lost(), fixedRun.lost());
        String replay = "replay: demo replay failback-trap --seed " + Runner.DEFAULT_SEED + "   (log sha256 "
                + trapRun.sha256().substring(0, 16) + ")   (.\\demo.cmd on Windows, ./demo.sh elsewhere)\n";
        return TimelinePrinter.plain(trap, trapRun) + contrast + replay;
    }

    /** Demo part 5: the scenario table over every shipped scenario, seed 42. */
    public static String table() {
        List<RunResult> results = new ArrayList<>();
        for (Scenario scenario : ScenarioLoader.load(SCENARIOS)) {
            results.add(Runner.run(scenario, Runner.DEFAULT_SEED, Runner::bondingGateway));
        }
        return ScenarioTable.format(results);
    }

    /** The whole demo, parts 1 to 6, with the flakecheck summary and readiness taken from the given report. */
    public static String demo(FlakeReport report) {
        int identical = 0;
        for (FlakeRow row : report.rows()) {
            identical += row.status() == FlakeStatus.FLAKY ? 0 : 1;
        }
        StringBuilder sb = new StringBuilder(HEADER + "\n" + headline() + table());
        sb.append(String.format(Locale.ROOT, "flakecheck: %d same-seed runs per scenario (seed %d), %d of %d"
                + " scenarios gave the same event log in every run\n", report.sameSeedRuns(), Runner.DEFAULT_SEED,
                identical, report.rows().size()));
        sb.append("  this guards the harness's own determinism; it does not detect real-world flakiness\n");
        for (String line : report.readiness()) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    /** Packets lost because the active link had carrier but passed nothing: the trap itself. */
    private static int notPassing(RunResult run) {
        int lost = 0;
        for (LossRun loss : run.lossRuns()) {
            if (loss.reason().equals(PacketOutcome.NOT_PASSING)) {
                lost += loss.packets();
            }
        }
        return lost;
    }
}
