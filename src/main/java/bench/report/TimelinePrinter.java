package bench.report;

import bench.gateway.Gateway;
import bench.gateway.Injection;
import bench.link.LinkSpec;
import bench.run.ChangeEvent;
import bench.run.EventLog;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.Scenario;
import bench.scenario.TimedInjection;
import bench.sim.Phase;
import bench.sim.Simulation;
import bench.traffic.LossRun;
import bench.traffic.PacketOutcome;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The plain timeline of one run: the time in ms, what happened in plain words using the link labels, and the
 * active link after it. Injections come from the scenario; link changes and loss runs come from the run.
 */
public final class TimelinePrinter {

    /** One line before sorting. At one time the phase order of the run applies: injections, polls, packets. */
    private record Row(long timeMs, Phase phase, String time, String what, ChangeEvent change) {
    }

    private TimelinePrinter() {
    }

    /** The story line, a column header, then one line per injection, link change and loss run, in time order. */
    public static String plain(Scenario scenario, RunResult result) {
        String first = firstActive(scenario, result);
        List<Row> rows = new ArrayList<>();
        for (TimedInjection timed : scenario.injections()) {
            String what = injected(scenario, timed.timeMs(), timed.injection());
            rows.add(new Row(timed.timeMs(), Phase.INJECT, Long.toString(timed.timeMs()), what, null));
        }
        List<String> used = new ArrayList<>();
        used.add(first);
        for (ChangeEvent change : result.changes()) {
            String moves = used.contains(change.to()) ? "traffic moves back to " : "traffic moves to ";
            String what = change.to() == null ? "no link is in use" : moves + label(scenario, change.to());
            used.add(change.to());
            rows.add(new Row(change.timeMs(), Phase.POLL, Long.toString(change.timeMs()), what, change));
        }
        for (LossRun run : result.lossRuns()) {
            String what = run.packets() + (run.packets() == 1 ? " packet" : " packets") + " lost: " + why(run.reason());
            rows.add(new Row(run.fromMs(), Phase.PACKET, run.fromMs() + "-" + run.toMs(), what, null));
        }
        rows.sort(Comparator.comparingLong(Row::timeMs).thenComparing(Row::phase));
        StringBuilder sb = new StringBuilder(scenario.name() + ": " + scenario.story() + "\n");
        sb.append(line("T(MS)", "WHAT HAPPENED", "ACTIVE"));
        String active = first;
        for (Row row : rows) {
            if (row.change() != null) {
                active = row.change().to();
            }
            sb.append(line(row.time(), row.what(), active == null ? "none" : active));
        }
        return sb.toString();
    }

    /** The link in use before the first change: that change's "from", else the bonding model's first choice. */
    private static String firstActive(Scenario scenario, RunResult result) {
        if (!result.changes().isEmpty()) {
            return result.changes().get(0).from();
        }
        Gateway gateway = Runner.bondingGateway(scenario);
        gateway.start(new Simulation(result.seed()), new EventLog());
        return gateway.activeLink().orElse(null);
    }

    private static String injected(Scenario scenario, long timeMs, Injection injection) {
        return switch (injection) {
            case Injection.CarrierDown down -> label(scenario, down.link()) + " loses its cable";
            case Injection.CarrierUp up when up.warmupMs() > 0 -> label(scenario, up.link())
                    + " has its cable back, passes nothing until " + (timeMs + up.warmupMs());
            case Injection.CarrierUp up -> label(scenario, up.link()) + " has its cable back";
            case Injection.Silent silent when silent.on() -> label(scenario, silent.link())
                    + " keeps carrier but passes nothing";
            case Injection.Silent silent -> label(scenario, silent.link()) + " passes traffic again";
            case Injection.Loss loss -> label(scenario, loss.link()) + " starts losing "
                    + Math.round(loss.percent()) + " percent of packets";
            case Injection.SetReselect set -> "primary_reselect set to " + set.value().name().toLowerCase(Locale.ROOT);
        };
    }

    /** A loss reason of ASSUMPTIONS 10 in plain words. */
    private static String why(String reason) {
        return switch (reason) {
            case PacketOutcome.NO_ACTIVE_LINK -> "no link is in use";
            case PacketOutcome.CARRIER_DOWN -> "active link has no carrier, still in use";
            case PacketOutcome.NOT_PASSING -> "active link has carrier but passes nothing";
            default -> "random loss on the active link";
        };
    }

    private static String label(Scenario scenario, String link) {
        for (LinkSpec spec : scenario.links()) {
            if (spec.name().equals(link)) {
                return spec.label();
            }
        }
        return link;
    }

    private static String line(String time, String what, String active) {
        return String.format(Locale.ROOT, "  %-11s %-60s %s\n", time, what, active);
    }
}
