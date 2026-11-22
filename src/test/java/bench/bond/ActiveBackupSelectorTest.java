package bench.bond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import bench.link.Duplex;
import bench.link.LinkSpec;
import bench.link.LinkState;
import bench.link.MonitorView;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Rules R07 to R12 on hand-built link states. The test moves the monitor views by hand, as the MiiMonitor would,
 * and calls the selector's event methods.
 */
class ActiveBackupSelectorTest {

    private static LinkState link(String name, int speedMbps, Duplex duplex, boolean carrierAtStart) {
        return new LinkState(new LinkSpec(name, speedMbps, duplex, carrierAtStart, name));
    }

    private static ActiveBackupSelector selector(String primary, Reselect policy) {
        return new ActiveBackupSelector(new BondConfig(100, 0, 0, primary, policy));
    }

    @Test
    @DisplayName("R07 option primary: when the active link fails, an up primary is used before earlier links")
    void r07PrimaryIsUsedWhileItIsAvailable() {
        // eth0 is the primary, declared last and slower, so the better policy keeps it out when it returns
        LinkState cell0 = link("cell0", 50, Duplex.FULL, true);
        LinkState cell1 = link("cell1", 50, Duplex.FULL, true);
        LinkState eth0 = link("eth0", 10, Duplex.FULL, false);
        List<LinkState> links = List.of(cell0, cell1, eth0);
        ActiveBackupSelector withPrimary = selector("eth0", Reselect.BETTER);
        assertEquals("cell0", withPrimary.initialActive(links));
        eth0.setView(MonitorView.UP, 2300);
        assertEquals("cell0", withPrimary.onLinkEnabled("eth0", links));
        cell0.setView(MonitorView.DOWN, 3100);
        assertEquals("eth0", withPrimary.onLinkDisabled("cell0", links));

        // With no primary the first up link in declaration order is used (ASSUMPTIONS 20)
        cell0.setView(MonitorView.UP, 0);
        ActiveBackupSelector noPrimary = selector(null, Reselect.BETTER);
        assertEquals("cell0", noPrimary.initialActive(links));
        cell0.setView(MonitorView.DOWN, 3100);
        assertEquals("cell1", noPrimary.onLinkDisabled("cell0", links));

        // A primary waiting out downdelay is not up, so it is not picked
        eth0.setView(MonitorView.GOING_DOWN, 3200);
        cell0.setView(MonitorView.UP, 3200);
        assertEquals("cell0", selector("eth0", Reselect.ALWAYS).initialActive(links));
    }

    @Test
    @DisplayName("R08 option primary_reselect (always): the primary takes over each time it is enabled")
    void r08AlwaysHandsBackToThePrimary() {
        // Slower and half duplex: the always policy does not compare
        LinkState eth0 = link("eth0", 10, Duplex.HALF, false);
        LinkState cell0 = link("cell0", 50, Duplex.FULL, true);
        LinkState cell1 = link("cell1", 50, Duplex.FULL, false);
        List<LinkState> links = List.of(eth0, cell0, cell1);
        ActiveBackupSelector selector = selector("eth0", Reselect.ALWAYS);
        assertEquals("cell0", selector.initialActive(links));
        for (int round = 1; round <= 2; round++) {
            eth0.setView(MonitorView.UP, round * 1000);
            assertEquals("eth0", selector.onLinkEnabled("eth0", links), "round " + round);
            eth0.setView(MonitorView.DOWN, round * 1000 + 500);
            assertEquals("cell0", selector.onLinkDisabled("eth0", links), "round " + round);
        }
        cell1.setView(MonitorView.UP, 3000);
        assertEquals("cell0", selector.onLinkEnabled("cell1", links), "a link that is not the primary");
    }

    @Test
    @DisplayName("R09 option primary_reselect (better): the returning primary takes over only if it is faster,"
            + " or full duplex at equal speed")
    void r09BetterComparesSpeedThenDuplex() {
        assertEquals("eth0", afterPrimaryReturnsUnderBetter(1000, Duplex.FULL, 50, Duplex.FULL));
        assertEquals("eth0", afterPrimaryReturnsUnderBetter(1000, Duplex.HALF, 50, Duplex.FULL));
        assertEquals("eth0", afterPrimaryReturnsUnderBetter(50, Duplex.FULL, 50, Duplex.HALF));
        assertEquals("cell0", afterPrimaryReturnsUnderBetter(50, Duplex.FULL, 50, Duplex.FULL));
        assertEquals("cell0", afterPrimaryReturnsUnderBetter(50, Duplex.HALF, 50, Duplex.HALF));
        assertEquals("cell0", afterPrimaryReturnsUnderBetter(50, Duplex.HALF, 50, Duplex.FULL));
        assertEquals("cell0", afterPrimaryReturnsUnderBetter(10, Duplex.FULL, 50, Duplex.HALF));
    }

    /** cell0 is active while the primary eth0 is down. Returns the active link after eth0 is enabled. */
    private static String afterPrimaryReturnsUnderBetter(int primarySpeed, Duplex primaryDuplex, int activeSpeed,
            Duplex activeDuplex) {
        LinkState eth0 = link("eth0", primarySpeed, primaryDuplex, false);
        LinkState cell0 = link("cell0", activeSpeed, activeDuplex, true);
        List<LinkState> links = List.of(eth0, cell0);
        ActiveBackupSelector selector = selector("eth0", Reselect.BETTER);
        assertEquals("cell0", selector.initialActive(links));
        eth0.setView(MonitorView.UP, 2300);
        return selector.onLinkEnabled("eth0", links);
    }

    @Test
    @DisplayName("R10 option primary_reselect (failure): the primary takes over only when the active link fails")
    void r10FailureWaitsForTheActiveLinkToFail() {
        LinkState eth0 = link("eth0", 1000, Duplex.FULL, false);
        LinkState cell0 = link("cell0", 50, Duplex.FULL, true);
        LinkState cell1 = link("cell1", 50, Duplex.FULL, true);
        List<LinkState> links = List.of(eth0, cell0, cell1);
        ActiveBackupSelector selector = selector("eth0", Reselect.FAILURE);
        assertEquals("cell0", selector.initialActive(links));
        eth0.setView(MonitorView.UP, 2300);
        assertEquals("cell0", selector.onLinkEnabled("eth0", links), "faster primary back, active link fine");
        cell1.setView(MonitorView.DOWN, 2500);
        assertEquals("cell0", selector.onLinkDisabled("cell1", links), "a link that is not active fails");
        cell0.setView(MonitorView.DOWN, 3100);
        assertEquals("eth0", selector.onLinkDisabled("cell0", links), "active link fails while the primary is up");

        // A stored policy change makes no choice at once: the immediate choice of R18 is the pending extension
        cell0.setView(MonitorView.UP, 0);
        eth0.setView(MonitorView.DOWN, 0);
        List<LinkState> two = List.of(cell0, eth0);
        ActiveBackupSelector stored = selector("eth0", Reselect.FAILURE);
        assertEquals("cell0", stored.initialActive(two));
        eth0.setView(MonitorView.UP, 2300);
        assertEquals("cell0", stored.onLinkEnabled("eth0", two));
        stored.setReselect(Reselect.ALWAYS);
        assertEquals(Reselect.ALWAYS, stored.reselect());
        assertEquals("cell0", stored.active());
    }

    @Test
    @DisplayName("R11 option primary_reselect (first ignored case): with no active link the first link back is"
            + " used, under every policy")
    void r11FirstLinkBackIsUsedUnderEveryPolicy() {
        for (Reselect policy : Reselect.values()) {
            LinkState eth0 = link("eth0", 1000, Duplex.FULL, false);
            LinkState cell1 = link("cell1", 10, Duplex.HALF, false);
            List<LinkState> links = List.of(eth0, cell1);
            ActiveBackupSelector selector = selector("eth0", policy);
            assertNull(selector.initialActive(links), policy.name());
            cell1.setView(MonitorView.UP, 2100);
            assertEquals("cell1", selector.onLinkEnabled("cell1", links), policy.name());
        }
    }

    @Test
    @DisplayName("R12 option primary_reselect (second ignored case): at the first enslave the primary is used,"
            + " under every policy")
    void r12FirstEnslaveUsesThePrimaryUnderEveryPolicy() {
        for (Reselect policy : Reselect.values()) {
            // Declared second and slower, so only this rule puts eth0 first
            List<LinkState> links = List.of(link("cell0", 50, Duplex.FULL, true), link("eth0", 10, Duplex.HALF, true));
            assertEquals("eth0", selector("eth0", policy).initialActive(links), policy.name());
        }
        List<LinkState> primaryDown = List.of(link("cell0", 50, Duplex.FULL, true),
                link("eth0", 1000, Duplex.FULL, false), link("cell1", 50, Duplex.FULL, true));
        assertEquals("cell0", selector("eth0", Reselect.ALWAYS).initialActive(primaryDown));
        List<LinkState> allDown = List.of(link("cell0", 50, Duplex.FULL, false),
                link("eth0", 1000, Duplex.FULL, false));
        assertNull(selector("eth0", Reselect.ALWAYS).initialActive(allDown));
    }
}
