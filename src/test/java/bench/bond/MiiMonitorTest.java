package bench.bond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import bench.gateway.GatewayListener;
import bench.link.Duplex;
import bench.link.LinkSpec;
import bench.link.LinkState;
import bench.link.MonitorView;
import bench.sim.Phase;
import bench.sim.Simulation;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Rules R01 to R06, R13, R14 and R16 on hand-built link states. Carrier changes are scheduled as injections and
 * the monitor polls in the same Simulation, as the gateway will run them.
 */
class MiiMonitorTest {

    private final Simulation sim = new Simulation(42);
    private final List<String> changes = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private final LinkState eth0 = link("eth0", true);
    private final LinkState cell0 = link("cell0", true);
    private ActiveBackupSelector selector;

    private static LinkState link(String name, boolean carrierAtStart) {
        return new LinkState(new LinkSpec(name, 50, Duplex.FULL, carrierAtStart, name));
    }

    /** Starts the bond as the gateway will: the first choice at t=0, then the monitor. Policy always. */
    private void start(int miimon, int updelay, int downdelay, String primary, LinkState... links) {
        BondConfig config = new BondConfig(miimon, updelay, downdelay, primary, Reselect.ALWAYS);
        selector = new ActiveBackupSelector(config);
        selector.initialActive(List.of(links));
        GatewayListener recorder = new GatewayListener() {
            @Override
            public void activeChanged(long t, String from, String to, String why) {
                changes.add(t + " " + from + " " + to);
            }

            @Override
            public void modelNote(long t, String text) {
                notes.add(t + " " + text);
            }
        };
        new MiiMonitor(config, sim, List.of(links), selector, recorder).start();
    }

    private void carrier(long t, LinkState link, boolean on) {
        sim.at(t, Phase.INJECT, () -> link.setCarrier(on));
    }

    private String activeAt(long t) {
        sim.runUntil(t);
        return selector.active();
    }

    @Test
    @DisplayName("R01 option miimon: carrier is read every miimon ms, so a loss is acted on at the next poll")
    void r01CarrierIsReadAtEveryPoll() {
        start(100, 0, 0, null, eth0, cell0);
        carrier(1050, eth0, false);
        carrier(1210, cell0, false);
        carrier(1290, cell0, true);
        assertEquals("eth0", activeAt(1099));
        assertEquals("cell0", activeAt(1100));
        assertEquals("cell0", activeAt(5000), "a loss undone between two polls is never seen");
        assertEquals(List.of("1100 eth0 cell0"), changes);
        assertEquals(List.of("1100 eth0 DOWN: carrier gone"), notes);
    }

    @Test
    @DisplayName("R02 option miimon: with miimon 0 nothing polls, so a carrier loss is never acted on")
    void r02MiimonZeroMeansNoPolls() {
        start(0, 200, 200, null, eth0, cell0);
        carrier(1050, eth0, false);
        assertEquals("eth0", activeAt(100_000));
        assertEquals(MonitorView.UP, eth0.view());
        assertEquals(List.of(), changes);
        assertEquals(List.of("0 miimon 0: no MII polls, so carrier changes are not acted on"), notes);
    }

    @Test
    @DisplayName("R03 option downdelay: a link seen without carrier is disabled only when downdelay ends")
    void r03DowndelayWait() {
        start(100, 0, 200, null, eth0, cell0);
        carrier(1050, eth0, false);
        carrier(1150, eth0, true);
        carrier(2050, eth0, false);
        assertEquals("eth0", activeAt(1100));
        assertEquals(MonitorView.GOING_DOWN, eth0.view());
        assertEquals("eth0", activeAt(1200));
        assertEquals(MonitorView.UP, eth0.view(), "carrier back inside the wait: nothing else changes");
        assertEquals("eth0", activeAt(2299));
        assertEquals("cell0", activeAt(2300));
        assertEquals(List.of("2300 eth0 cell0"), changes);
    }

    @Test
    @DisplayName("R04 option downdelay: 250 with miimon 100 acts as 200")
    void r04DowndelayIsCutToAWholeMultipleOfMiimon() {
        start(100, 0, 250, null, eth0, cell0);
        carrier(1050, eth0, false);
        assertEquals("eth0", activeAt(1299));
        assertEquals("cell0", activeAt(1300));
        assertEquals(List.of("1300 eth0 cell0"), changes);
        assertEquals("0 downdelay 250 acts as 200: cut to a whole multiple of miimon 100", notes.get(0));
    }

    @Test
    @DisplayName("R05 option updelay: a link seen with carrier again is enabled only when updelay ends")
    void r05UpdelayWait() {
        start(100, 200, 0, "eth0", eth0, cell0);
        carrier(1050, eth0, false);
        carrier(2050, eth0, true);
        assertEquals("cell0", activeAt(2100));
        assertEquals(MonitorView.GOING_UP, eth0.view());
        assertEquals("cell0", activeAt(2299));
        assertEquals("eth0", activeAt(2300));
        assertEquals(List.of("1100 eth0 cell0", "2300 cell0 eth0"), changes);
        assertEquals(List.of(), notes.stream().filter(note -> note.contains(" acts as ")).toList());
    }

    @Test
    @DisplayName("R06 option updelay: 290 with miimon 100 acts as 200")
    void r06UpdelayIsCutToAWholeMultipleOfMiimon() {
        start(100, 290, 0, "eth0", eth0, cell0);
        carrier(1050, eth0, false);
        carrier(2050, eth0, true);
        assertEquals("cell0", activeAt(2299));
        assertEquals("eth0", activeAt(2300));
        assertEquals(List.of("1100 eth0 cell0", "2300 cell0 eth0"), changes);
        assertEquals("0 updelay 290 acts as 200: cut to a whole multiple of miimon 100", notes.get(0));
    }

    @Test
    @DisplayName("R13 section 13.1: with no active link, updelay is skipped for the first link seen back")
    void r13UpdelayIsSkippedWithNoActiveLink() {
        start(100, 200, 0, "eth0", eth0, cell0);
        carrier(1030, cell0, false);
        carrier(1150, eth0, false);
        carrier(2030, cell0, true);
        carrier(2250, eth0, true);
        assertNull(activeAt(1200));
        assertEquals("cell0", activeAt(2100));
        assertEquals("cell0", activeAt(2499), "with a link active again, eth0 waits out its updelay");
        assertEquals("eth0", activeAt(2500));
        assertEquals(List.of("1200 eth0 null", "2100 null cell0", "2500 cell0 eth0"), changes);
    }

    @Test
    @DisplayName("R14 section 13.1: with no active link, the link that began waiting earliest is used at once")
    void r14EarliestWaitingLinkIsUsedAtOnce() {
        LinkState late = link("cell0", false);
        LinkState early = link("cell1", false);
        start(100, 500, 0, null, eth0, late, early);
        carrier(1030, early, true);
        carrier(1130, late, true);
        carrier(1250, eth0, false);
        assertEquals("eth0", activeAt(1299));
        assertEquals("cell1", activeAt(1300), "declared after cell0, but waiting since 1100");
        assertEquals(MonitorView.GOING_UP, late.view());
        assertEquals("cell1", activeAt(3000));
        assertEquals(MonitorView.UP, late.view());
        assertEquals(List.of("1300 eth0 cell1"), changes);
    }

    @Test
    @DisplayName("R16 section 13.1: updelay absorbs a link bouncing while it comes back")
    void r16UpdelayAbsorbsShortBounces() {
        start(100, 300, 0, "eth0", eth0, cell0);
        carrier(1050, eth0, false);
        carrier(2030, eth0, true);
        carrier(2150, eth0, false);
        carrier(2230, eth0, true);
        carrier(2350, eth0, false);
        carrier(2430, eth0, true);
        assertEquals("cell0", activeAt(2799));
        assertEquals("eth0", activeAt(2800));
        assertEquals(List.of("1100 eth0 cell0", "2800 cell0 eth0"), changes);
        List<String> cancelled = notes.stream().filter(note -> note.endsWith("before updelay ended")).toList();
        assertEquals(List.of("2200 eth0 DOWN: carrier gone before updelay ended",
                "2400 eth0 DOWN: carrier gone before updelay ended"), cancelled);
    }
}
