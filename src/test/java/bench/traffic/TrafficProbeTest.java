package bench.traffic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.bond.BondConfig;
import bench.bond.Reselect;
import bench.gateway.BondingGateway;
import bench.gateway.GatewayListener;
import bench.gateway.Injection;
import bench.link.Duplex;
import bench.link.LinkSpec;
import bench.sim.Phase;
import bench.sim.Simulation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The probe sending through a BondingGateway (ASSUMPTIONS 10 and 11): each loss reason produced once, the reasons
 * checked in their order, and sent equal to delivered plus lost. Every packet goes out every 10 ms.
 */
class TrafficProbeTest {

    private static final BondConfig CONFIG = new BondConfig(100, 0, 200, null, Reselect.ALWAYS);
    private final Simulation sim = new Simulation(7);
    private BondingGateway gateway;

    private static LinkSpec link(String name, boolean carrierAtStart) {
        return new LinkSpec(name, 50, Duplex.FULL, carrierAtStart, name);
    }

    private TrafficProbe start(long durationMs, LinkSpec... links) {
        gateway = new BondingGateway(CONFIG, List.of(links));
        gateway.start(sim, new GatewayListener() {
            @Override
            public void activeChanged(long t, String from, String to, String why) {
            }

            @Override
            public void modelNote(long t, String text) {
            }
        });
        TrafficProbe probe = new TrafficProbe(sim, gateway, 10, durationMs);
        probe.start();
        return probe;
    }

    private void at(long t, Injection injection) {
        sim.at(t, Phase.INJECT, () -> gateway.inject(injection));
    }

    @Test
    void noActiveLinkWhenNoLinkHasCarrierAtStart() {
        TrafficProbe probe = start(100, link("cell0", false), link("cell1", false));
        sim.runUntil(100);
        assertEquals(10, probe.sent(), "0 to 90 ms; a packet at the duration itself is not sent");
        assertEquals(0, probe.delivered());
        assertEquals(10, probe.lost());
        assertEquals(List.of(new LossRun(0, 90, 10, PacketOutcome.NO_ACTIVE_LINK)), probe.lossRuns());
    }

    @Test
    void carrierDownWhileTheActiveLinkWaitsOutDowndelayIsCheckedBeforeSilence() {
        TrafficProbe probe = start(400, link("cell0", true), link("cell1", true));
        at(50, new Injection.CarrierDown("cell0"));
        at(50, new Injection.Silent("cell0", true));
        sim.runUntil(400);
        assertEquals(Optional.of("cell1"), gateway.activeLink(), "cell0 disabled at the 300 poll");
        assertEquals(List.of(new LossRun(50, 290, 25, PacketOutcome.CARRIER_DOWN)), probe.lossRuns());
        assertEquals(40, probe.sent());
        assertEquals(15, probe.delivered());
        assertEquals(25, probe.lost());
    }

    @Test
    void notPassingDuringAWarmupAndASilenceWithEachRunSplitByReasonOrByADeliveredPacket() {
        TrafficProbe probe = start(250, link("cell0", true), link("cell1", true));
        at(10, new Injection.CarrierDown("cell0"));
        at(20, new Injection.CarrierUp("cell0", 50));
        at(150, new Injection.Silent("cell0", true));
        at(200, new Injection.Silent("cell0", false));
        sim.runUntil(250);
        List<LossRun> expected = List.of(new LossRun(10, 10, 1, PacketOutcome.CARRIER_DOWN),
                new LossRun(20, 60, 5, PacketOutcome.NOT_PASSING),
                new LossRun(150, 190, 5, PacketOutcome.NOT_PASSING));
        assertEquals(expected, probe.lossRuns(), "the monitor never saw the loss, but the warm-up still counts");
        assertEquals(25, probe.sent());
        assertEquals(14, probe.delivered());
        assertEquals(11, probe.lost());
    }

    /**
     * Regression: a loss run stops at a change of the active link even when the reason stays the same. cell1 loses
     * carrier at 250, but its view is still UP at the 300 poll that disables cell0 (ASSUMPTIONS 13).
     */
    @Test
    void aLossRunEndsWhenTheActiveLinkChanges() {
        TrafficProbe probe = start(600, link("cell0", true), link("cell1", true));
        at(50, new Injection.CarrierDown("cell0"));
        at(250, new Injection.CarrierDown("cell1"));
        sim.runUntil(600);
        assertEquals(List.of(new LossRun(50, 290, 25, PacketOutcome.CARRIER_DOWN),
                new LossRun(300, 490, 20, PacketOutcome.CARRIER_DOWN),
                new LossRun(500, 590, 10, PacketOutcome.NO_ACTIVE_LINK)), probe.lossRuns());
    }

    @Test
    void randomLossDrawsOncePerPassingPacketInPacketOrder() {
        TrafficProbe probe = start(200, link("cell0", true));
        at(0, new Injection.Loss("cell0", 50));
        at(100, new Injection.Silent("cell0", true));
        at(150, new Injection.Silent("cell0", false));
        sim.runUntil(200);
        Random replica = new Random(7);
        List<String> expected = new ArrayList<>();
        int randomLosses = 0;
        for (long t = 0; t < 200; t += 10) {
            if (t >= 100 && t < 150) {
                expected.add(t + " " + PacketOutcome.NOT_PASSING);
            } else if (replica.nextDouble() * 100 < 50) {
                expected.add(t + " " + PacketOutcome.RANDOM_LOSS);
                randomLosses++;
            }
        }
        assertTrue(randomLosses > 0, "seed 7 loses at least one packet at random: " + expected);
        assertEquals(expected, lostPackets(probe.lossRuns()));
        assertEquals(replica.nextDouble(), sim.random().nextDouble(), "15 draws in all, none for a silent packet");
    }

    @Test
    void sentIsDeliveredPlusLostOverARunWithEveryReason() {
        TrafficProbe probe = start(6000, link("cell0", true), link("cell1", true));
        at(1000, new Injection.Loss("cell0", 30));
        at(1000, new Injection.Loss("cell1", 20));
        at(3050, new Injection.CarrierDown("cell0"));
        at(4000, new Injection.Silent("cell1", true));
        at(4500, new Injection.CarrierDown("cell1"));
        sim.runUntil(6000);
        assertEquals(600, probe.sent());
        assertEquals(probe.sent(), probe.delivered() + probe.lost());
        assertEquals(probe.lost(), lostPackets(probe.lossRuns()).size());
        Set<String> reasons = new TreeSet<>();
        for (LossRun run : probe.lossRuns()) {
            reasons.add(run.reason());
        }
        assertEquals(Set.of("CARRIER_DOWN", "NOT_PASSING", "NO_ACTIVE_LINK", "RANDOM_LOSS"), reasons);
        List<LossRun> runs = probe.lossRuns();
        assertEquals(new LossRun(4700, 5990, 130, PacketOutcome.NO_ACTIVE_LINK), runs.get(runs.size() - 1));

        assertThrows(IllegalArgumentException.class, () -> new TrafficProbe(sim, gateway, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> new TrafficProbe(sim, gateway, 10, -1));
    }

    /** Each lost packet as "time reason", read back from the runs; a run's packet count must match its span. */
    private static List<String> lostPackets(List<LossRun> runs) {
        List<String> packets = new ArrayList<>();
        for (LossRun run : runs) {
            assertEquals(run.packets(), (run.toMs() - run.fromMs()) / 10 + 1, run.toString());
            for (long t = run.fromMs(); t <= run.toMs(); t += 10) {
                packets.add(t + " " + run.reason());
            }
        }
        return packets;
    }
}
