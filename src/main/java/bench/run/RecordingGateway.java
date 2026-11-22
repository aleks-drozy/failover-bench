package bench.run;

import bench.gateway.Gateway;
import bench.gateway.GatewayListener;
import bench.gateway.Injection;
import bench.sim.Simulation;
import bench.traffic.PacketOutcome;
import java.util.Optional;

/**
 * Stands between the probe and the gateway under test. It passes every call on unchanged, writes a line to the
 * event log for each lost packet, and measures outages: a run of consecutive lost packets, whatever the reasons,
 * lasts from its first lost packet to the next packet sent, or to the end of the run if none follows.
 */
final class RecordingGateway implements Gateway {

    private final Gateway gateway;
    private final EventLog log;
    private long outageFromMs = -1;
    private long longestOutageMs;

    RecordingGateway(Gateway gateway, EventLog log) {
        this.gateway = gateway;
        this.log = log;
    }

    @Override
    public void start(Simulation sim, GatewayListener listener) {
        gateway.start(sim, listener);
    }

    @Override
    public void inject(Injection injection) {
        gateway.inject(injection);
    }

    @Override
    public Optional<String> activeLink() {
        return gateway.activeLink();
    }

    @Override
    public PacketOutcome send(long nowMs) {
        PacketOutcome outcome = gateway.send(nowMs);
        if (outcome.delivered()) {
            endOutage(nowMs);
        } else {
            log.lost(nowMs, outcome.reason());
            if (outageFromMs < 0) {
                outageFromMs = nowMs;
            }
        }
        return outcome;
    }

    /** The longest outage of the run, 0 with no loss. An outage still going at the end lasts to endMs. */
    long longestOutageMs(long endMs) {
        endOutage(endMs);
        return longestOutageMs;
    }

    private void endOutage(long nowMs) {
        if (outageFromMs >= 0) {
            longestOutageMs = Math.max(longestOutageMs, nowMs - outageFromMs);
            outageFromMs = -1;
        }
    }
}
