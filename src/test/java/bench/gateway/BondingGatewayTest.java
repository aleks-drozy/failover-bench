package bench.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
 * Rules R15 and R17, which need packets to show, and the gateway's own duties: the injections of ASSUMPTIONS 9,
 * a policy change that is only stored, and misuse. The two rule tests complete R01 to R17. The first choice at
 * t=0 is not a link change, so the change lists below start with the first failover.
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

    @Test
    void carrierUpOnALinkThatHasCarrierChangesNothingItsWarmupIncluded() {
        Simulation sim = new Simulation(42);
        BondingGateway gateway = started(sim, new BondConfig(100, 0, 0, null, Reselect.ALWAYS),
                link("eth0", 1000, true), link("cell0", 50, true));
        at(sim, 500, gateway, new Injection.CarrierUp("eth0", 1000));
        sim.runUntil(600);
        assertEquals(new PacketOutcome(true, null), gateway.send(600));
        at(sim, 710, gateway, new Injection.CarrierDown("eth0"));
        at(sim, 750, gateway, new Injection.CarrierUp("eth0", 1000));
        sim.runUntil(800);
        assertEquals(Optional.of("eth0"), gateway.activeLink(), "the loss was undone before the 800 poll");
        assertEquals(new PacketOutcome(false, PacketOutcome.NOT_PASSING), gateway.send(800));
        sim.runUntil(1750);
        assertEquals(new PacketOutcome(true, null), gateway.send(1750), "passing again from 750 plus 1000");
    }

    @Test
    void setReselectStoresThePolicyForTheNextTimeThePrimaryIsEnabled() {
        Simulation sim = new Simulation(42);
        BondingGateway gateway = started(sim, new BondConfig(100, 0, 0, "eth0", Reselect.FAILURE),
                link("eth0", 1000, true), link("cell0", 50, true));
        at(sim, 1050, gateway, new Injection.CarrierDown("eth0"));
        at(sim, 1500, gateway, new Injection.SetReselect(Reselect.ALWAYS));
        at(sim, 2030, gateway, new Injection.CarrierUp("eth0", 0));
        sim.runUntil(3000);
        assertEquals(List.of("1100 eth0 cell0", "2100 cell0 eth0"), changes, "under failure cell0 would stay");
        assertTrue(notes.contains("1500 primary_reselect always stored, no new choice made (R18 not built)"));
    }

    @Test
    void misuseIsRefused() {
        Simulation sim = new Simulation(42);
        BondConfig config = new BondConfig(100, 0, 0, null, Reselect.ALWAYS);
        BondingGateway notStarted = new BondingGateway(config, List.of(link("eth0", 1000, true)));
        assertThrows(IllegalStateException.class, () -> notStarted.send(0));
        assertThrows(IllegalStateException.class, () -> notStarted.inject(new Injection.CarrierDown("eth0")));
        BondingGateway gateway = started(sim, config, link("eth0", 1000, true));
        assertThrows(IllegalStateException.class, () -> gateway.start(sim, recorder), "one run per gateway");
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class,
                () -> gateway.inject(new Injection.Silent("wifi0", true)));
        assertEquals("no link named wifi0", unknown.getMessage());
    }
}
