package bench.run;

import bench.gateway.BondingGateway;
import bench.gateway.Gateway;
import bench.scenario.Expectation;
import bench.scenario.Scenario;
import bench.scenario.TimedInjection;
import bench.sim.Phase;
import bench.sim.Simulation;
import bench.traffic.TrafficProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Runs one scenario against a gateway on a fresh virtual clock and checks its expectations (SCENARIO_FORMAT.md,
 * Expectations). The gateway is made by a function of the scenario, so it can be built with that scenario's links
 * and options (DECISIONS.md S3).
 */
public final class Runner {

    /** The seed of every run that names none: run without --seed, flakecheck, the demo and the README blocks. */
    public static final long DEFAULT_SEED = 42;

    private Runner() {
    }

    /** The gateway under test in this repo: the bonding model with the scenario's options and links. */
    public static Gateway bondingGateway(Scenario scenario) {
        return new BondingGateway(scenario.config(), scenario.links());
    }

    /**
     * One run from t=0 to the duration, both included (ASSUMPTIONS 19). The scenario lists its injections in file
     * order and they are scheduled in that order in the INJECT phase; the Simulation runs events of one time and
     * phase in the order they were scheduled, so injections at the same millisecond run in file order (ASSUMPTIONS
     * 5). The gateway makes its first choice before any of them (ASSUMPTIONS 8), and the log records it.
     */
    public static RunResult run(Scenario scenario, long seed, Function<Scenario, Gateway> gateways) {
        EventLog log = new EventLog();
        RecordingGateway gateway = new RecordingGateway(gateways.apply(scenario), log);
        Simulation sim = new Simulation(seed);
        for (TimedInjection timed : scenario.injections()) {
            sim.at(timed.timeMs(), Phase.INJECT, () -> {
                log.inject(sim.now(), timed.injection());
                gateway.inject(timed.injection());
            });
        }
        gateway.start(sim, log);
        String firstActive = gateway.activeLink().orElse(null);
        log.start(sim.now(), firstActive);
        TrafficProbe probe = new TrafficProbe(sim, gateway, scenario.probeEveryMs(), scenario.durationMs());
        probe.start();
        sim.runUntil(scenario.durationMs());
        log.end(probe.sent(), probe.delivered(), probe.lost());

        List<ChangeEvent> changes = log.changes();
        List<ExpectationResult> results = new ArrayList<>();
        for (Expectation expectation : scenario.expectations()) {
            results.add(check(expectation, firstActive, changes, probe.lost()));
        }
        List<String> lines = log.lines();
        return new RunResult(scenario.name(), seed, lines, EventLog.sha256(lines), probe.sent(), probe.delivered(),
                probe.lost(), firstActive, changes, probe.lossRuns(), results);
    }

    private static ExpectationResult check(Expectation expectation, String firstActive, List<ChangeEvent> changes,
            int lost) {
        int changeCount = changes.size();
        return switch (expectation) {
            case Expectation.ActiveAt a -> {
                String active = activeAt(a.timeMs(), firstActive, changes);
                String actual = "active " + EventLog.orNone(active) + " at " + a.timeMs();
                yield new ExpectationResult(a, Objects.equals(active, a.link()), actual);
            }
            case Expectation.Changes c -> new ExpectationResult(c, changeCount == c.n(), "changes " + changeCount);
            case Expectation.LostExactly l -> new ExpectationResult(l, lost == l.n(), "lost " + lost);
            case Expectation.LostAtMost l -> new ExpectationResult(l, lost <= l.n(), "lost " + lost);
            case Expectation.NoChangeBetween n -> {
                int count = changesBetween(n.fromMs(), n.toMs(), changes);
                String actual = count + " changes between " + n.fromMs() + " " + n.toMs();
                yield new ExpectationResult(n, count == 0, actual);
            }
        };
    }

    /** The active link after everything at that millisecond: the last change at or before it, else the first. */
    private static String activeAt(long timeMs, String firstActive, List<ChangeEvent> changes) {
        String active = firstActive;
        for (ChangeEvent change : changes) {
            if (change.timeMs() <= timeMs) {
                active = change.to();
            }
        }
        return active;
    }

    /** Changes after fromMs and up to and including toMs. */
    private static int changesBetween(long fromMs, long toMs, List<ChangeEvent> changes) {
        int count = 0;
        for (ChangeEvent change : changes) {
            if (change.timeMs() > fromMs && change.timeMs() <= toMs) {
                count++;
            }
        }
        return count;
    }
}
