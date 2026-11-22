package bench.bond;

import bench.link.Duplex;
import bench.link.LinkState;
import bench.link.MonitorView;
import java.util.List;
import java.util.Objects;

/**
 * Picks the active link of the active-backup bond. It holds the active link name, null for none, and each event
 * method returns the active link after the event. It reads the monitor views but never changes them: the
 * MiiMonitor does that. "Up" means the view UP, so a link waiting out downdelay is never picked as a new active
 * link (ASSUMPTIONS.md, terms).
 */
public final class ActiveBackupSelector {

    private final String primary;
    private Reselect reselect;
    private String active;

    public ActiveBackupSelector(BondConfig config) {
        this.primary = config.primary();
        this.reselect = config.reselect();
    }

    /** The active link name, or null for none. */
    public String active() {
        return active;
    }

    public Reselect reselect() {
        return reselect;
    }

    /**
     * Stores a new policy for the events that follow. It makes no choice now: the immediate choice of rule R18 is
     * the pending hand-written extension (ASSUMPTIONS 18).
     */
    public void setReselect(Reselect value) {
        reselect = Objects.requireNonNull(value, "value");
    }

    /** The first enslave (ASSUMPTIONS 8 and 20, rule R12): under any policy, the primary if it is up. */
    public String initialActive(List<LinkState> links) {
        active = primaryOrFirstUp(links);
        return active;
    }

    /**
     * A link was disabled (ASSUMPTIONS 6). If it was the active link: the primary if it is up, else the first up
     * link in declaration order, else none. A link waiting out updelay is the caller's next step, onNoActiveLink.
     */
    public String onLinkDisabled(String link, List<LinkState> links) {
        if (link.equals(active)) {
            active = primaryOrFirstUp(links);
        }
        return active;
    }

    /**
     * A link was enabled (ASSUMPTIONS 14). With no active link it is used whatever the policy (rule R11).
     * Otherwise only the primary can take over: always (R08), if better (ASSUMPTIONS 7, R09), never (R10).
     */
    public String onLinkEnabled(String link, List<LinkState> links) {
        if (active == null) {
            active = link;
        } else if (link.equals(primary) && takesOver(find(link, links), find(active, links))) {
            active = link;
        }
        return active;
    }

    /**
     * Called when the active link was lost and no link is up (ASSUMPTIONS 16, rule R14). The link in GOING_UP that
     * started waiting earliest becomes active, equal start times going to declaration order; the caller enables
     * it. Null when no link is waiting. With an active link already, nothing changes.
     */
    public String onNoActiveLink(List<LinkState> links) {
        if (active != null) {
            return active;
        }
        LinkState earliest = null;
        for (LinkState link : links) {
            boolean waiting = link.view() == MonitorView.GOING_UP;
            if (waiting && (earliest == null || link.waitStartMs() < earliest.waitStartMs())) {
                earliest = link;
            }
        }
        if (earliest != null) {
            active = earliest.name();
        }
        return active;
    }

    private boolean takesOver(LinkState returningPrimary, LinkState current) {
        return switch (reselect) {
            case ALWAYS -> true;
            case BETTER -> isBetter(returningPrimary, current);
            case FAILURE -> false;
        };
    }

    /** ASSUMPTIONS 7: a higher speed, or the same speed with full duplex against half. */
    private static boolean isBetter(LinkState a, LinkState b) {
        int speedA = a.spec().speedMbps();
        int speedB = b.spec().speedMbps();
        boolean fullAgainstHalf = a.spec().duplex() == Duplex.FULL && b.spec().duplex() == Duplex.HALF;
        return speedA > speedB || (speedA == speedB && fullAgainstHalf);
    }

    private String primaryOrFirstUp(List<LinkState> links) {
        String firstUp = null;
        for (LinkState link : links) {
            if (link.view() != MonitorView.UP) {
                continue;
            }
            if (link.name().equals(primary)) {
                return primary;
            }
            if (firstUp == null) {
                firstUp = link.name();
            }
        }
        return firstUp;
    }

    /** The link with this name. Package-private so the monitor can enable the link chosen by onNoActiveLink. */
    static LinkState find(String name, List<LinkState> links) {
        for (LinkState link : links) {
            if (link.name().equals(name)) {
                return link;
            }
        }
        throw new IllegalArgumentException("no link named " + name);
    }
}
