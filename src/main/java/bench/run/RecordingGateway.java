package bench.run;

import bench.gateway.Gateway;
import bench.gateway.GatewayListener;
import bench.gateway.Injection;
import bench.sim.Simulation;
import bench.traffic.PacketOutcome;
import java.util.Optional;

/**
 * Stands between the probe and the gateway under test. It passes every call on unchanged and writes a line to the
 * event log for each lost packet.
 */
final class RecordingGateway implements Gateway {

    private final Gateway gateway;
    private final EventLog log;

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
        if (!outcome.delivered()) {
            log.lost(nowMs, outcome.reason());
        }
        return outcome;
    }
}
