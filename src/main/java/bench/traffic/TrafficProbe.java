package bench.traffic;

import bench.gateway.Gateway;
import bench.sim.Phase;
import bench.sim.Simulation;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The constant-rate probe (ASSUMPTIONS 10): one packet every interval from t=0 up to, not including, the duration,
 * each sent through the gateway in the PACKET phase. It counts the outcomes and groups lost packets into runs.
 */
public final class TrafficProbe {

    private final Simulation sim;
    private final Gateway gateway;
    private final int intervalMs;
    private final long durationMs;
    private final List<LossRun> lossRuns = new ArrayList<>();
    private int sent;
    private int delivered;
    private int lost;
    private boolean previousLost;
    private String previousActive;

    public TrafficProbe(Simulation sim, Gateway gateway, int intervalMs, long durationMs) {
        if (intervalMs <= 0 || durationMs < 0) {
            throw new IllegalArgumentException("the interval must be above 0 and the duration 0 or more");
        }
        this.sim = Objects.requireNonNull(sim, "sim");
        this.gateway = Objects.requireNonNull(gateway, "gateway");
        this.intervalMs = intervalMs;
        this.durationMs = durationMs;
    }

    /** Schedules the first packet at t=0; each packet schedules the next. */
    public void start() {
        if (durationMs > 0) {
            sim.at(0, Phase.PACKET, this::sendOne);
        }
    }

    public int sent() {
        return sent;
    }

    public int delivered() {
        return delivered;
    }

    public int lost() {
        return lost;
    }

    /** The loss runs so far, in time order. */
    public List<LossRun> lossRuns() {
        return List.copyOf(lossRuns);
    }

    private void sendOne() {
        long now = sim.now();
        String active = gateway.activeLink().orElse(null);
        PacketOutcome outcome = gateway.send(now);
        sent++;
        if (outcome.delivered()) {
            delivered++;
        } else {
            lost++;
            addToLossRuns(now, Objects.requireNonNull(outcome.reason(), "a lost packet needs a reason"), active);
        }
        previousLost = !outcome.delivered();
        previousActive = active;
        long next = now + intervalMs;
        if (next < durationMs) {
            sim.at(next, Phase.PACKET, this::sendOne);
        }
    }

    /**
     * A lost packet extends the last run when the packet just before it was lost for the same reason on the same
     * active link (or with none), so a run never spans a change of the active link.
     */
    private void addToLossRuns(long now, String reason, String active) {
        int last = lossRuns.size() - 1;
        if (previousLost && lossRuns.get(last).reason().equals(reason) && Objects.equals(active, previousActive)) {
            LossRun run = lossRuns.get(last);
            lossRuns.set(last, new LossRun(run.fromMs(), now, run.packets() + 1, reason));
        } else {
            lossRuns.add(new LossRun(now, now, 1, reason));
        }
    }
}
