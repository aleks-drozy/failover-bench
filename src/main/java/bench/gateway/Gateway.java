package bench.gateway;

import bench.sim.Simulation;
import bench.traffic.PacketOutcome;
import java.util.Optional;

/** The only boundary through which the harness drives and observes the system under test. */
public interface Gateway {

    void start(Simulation sim, GatewayListener listener);

    void inject(Injection injection);

    Optional<String> activeLink();

    PacketOutcome send(long nowMs);
}
