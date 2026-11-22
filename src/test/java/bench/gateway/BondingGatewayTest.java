package bench.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;

import bench.bond.BondConfig;
import bench.bond.Reselect;
import bench.link.Duplex;
import bench.link.LinkSpec;
import bench.sim.Phase;
import bench.sim.Simulation;
import bench.traffic.LossRun;
import bench.traffic.PacketOutcome;
import bench.traffic.TrafficProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Rules R15 and R17, which need packets to show. The two rule tests complete R01 to R17. The first choice at t=0 is
 * not a link change, so the change lists below start with the first failover.
 */
class BondingGatewayTest {

    private final List<String> changes = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private final GatewayListener recorder = new GatewayListener() {
        @Override
        public void activeChanged(long t, String from, String to, String why) {
            changes.add(t + " " + from + " " + to);
        }

        @Override
        public void modelNote(long t, String text) {
            notes.add(t + " " + text);
        }
    };

    private static LinkSpec link(String name, int speedMbps, boolean carrierAtStart) {
        return new LinkSpec(name, speedMbps, Duplex.FULL, carrierAtStart, name);
    }

    private BondingGateway started(Simulation sim, BondConfig config, LinkSpec... links) {
        BondingGateway gateway = new BondingGateway(config, List.of(links));
        gateway.start(sim, recorder);
        return gateway;
    }

    private static void at(Simulation sim, long t, Gateway gateway, Injection injection) {
        sim.at(t, Phase.INJECT, () -> gateway.inject(injection));
    }

    /** The failback-trap story on hand-built links: eth0 has carrier again at 2030 but passes only from 2530. */
    private TrafficProbe trap(int updelayMs) {
        Simulation sim = new Simulation(42);
        BondingGateway gateway = started(sim, new BondConfig(100, updelayMs, 0, "eth0", Reselect.ALWAYS),
                link("eth0", 1000, true), link("cell0", 50, true));
        TrafficProbe probe = new TrafficProbe(sim, gateway, 10, 3500);
        probe.start();
        at(sim, 1050, gateway, new Injection.CarrierDown("eth0"));
        at(sim, 2030, gateway, new Injection.CarrierUp("eth0", 500));
        sim.runUntil(3500);
        return probe;
    }

    @Test
    @DisplayName("R15 section 13.1: a link can have carrier before it passes traffic, and updelay is the remedy")
    void r15UpdelayIsTheRemedyForALinkThatIsNotPassingYet() {
        TrafficProbe tooShort = trap(200);
        assertEquals(List.of("1100 eth0 cell0", "2300 cell0 eth0"), changes);
        LossRun cablePull = new LossRun(1050, 1090, 5, PacketOutcome.CARRIER_DOWN);
        LossRun trapped = new LossRun(2300, 2520, 23, PacketOutcome.NOT_PASSING);
        assertEquals(List.of(cablePull, trapped), tooShort.lossRuns());

        changes.clear();
        TrafficProbe longEnough = trap(600);
        assertEquals(List.of("1100 eth0 cell0", "2700 cell0 eth0"), changes);
        assertEquals(List.of(cablePull), longEnough.lossRuns(), "eth0 passes from 2530, before the 2700 poll");
    }

    @Test
    @DisplayName("R17 section 7.3: the monitor reads carrier only, so a link that keeps carrier but passes nothing"
            + " is not failed over")
    void r17ASilentLinkIsNotFailedOver() {
        Simulation sim = new Simulation(42);
        BondingGateway gateway = started(sim, new BondConfig(100, 0, 0, null, Reselect.ALWAYS),
                link("cell0", 50, true), link("cell1", 50, true));
        TrafficProbe probe = new TrafficProbe(sim, gateway, 10, 4000);
        probe.start();
        at(sim, 1050, gateway, new Injection.Silent("cell0", true));
        at(sim, 3050, gateway, new Injection.Silent("cell0", false));
        sim.runUntil(2000);
        assertEquals(Optional.of("cell0"), gateway.activeLink(), "silent for 950 ms and still active");
        sim.runUntil(4000);
        assertEquals(Optional.of("cell0"), gateway.activeLink());
        assertEquals(List.of(), changes);
        assertEquals(List.of(), notes, "no poll saw a carrier change");
        assertEquals(List.of(new LossRun(1050, 3040, 200, PacketOutcome.NOT_PASSING)), probe.lossRuns());
    }
}
