package bench.bond;

import bench.gateway.GatewayListener;
import bench.link.LinkState;
import bench.link.MonitorView;
import bench.sim.Phase;
import bench.sim.Simulation;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The MII monitor. Every miimon ms it reads the carrier of each link in declaration order, moves that link's
 * monitor view, and tells the selector when a link is disabled or enabled (ASSUMPTIONS 1, 3, 4 and 13). Each view
 * change is reported as a model note, and each change of the active link through activeChanged.
 */
public final class MiiMonitor {

    private final BondConfig config;
    private final Simulation sim;
    private final List<LinkState> links;
    private final ActiveBackupSelector selector;
    private final GatewayListener listener;

    /** The links are in declaration order, and the selector has already made the first choice at t=0. */
    public MiiMonitor(BondConfig config, Simulation sim, List<LinkState> links, ActiveBackupSelector selector,
            GatewayListener listener) {
        this.config = Objects.requireNonNull(config, "config");
        this.sim = Objects.requireNonNull(sim, "sim");
        this.links = List.copyOf(links);
        this.selector = Objects.requireNonNull(selector, "selector");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Called at t=0. Schedules the first poll at miimon; each poll schedules the next (ASSUMPTIONS 1). With miimon
     * 0 there are no polls at all (ASSUMPTIONS 17). A delay cut by ASSUMPTIONS 2 gets a model note.
     */
    public void start() {
        long now = sim.now();
        if (config.miimonMs() == 0) {
            listener.modelNote(now, "miimon 0: no MII polls, so carrier changes are not acted on");
            return;
        }
        noteIfCut(now, "downdelay", config.downdelayMs(), config.effectiveDowndelayMs());
        noteIfCut(now, "updelay", config.updelayMs(), config.effectiveUpdelayMs());
        sim.at(config.miimonMs(), Phase.POLL, this::poll);
    }

    private void noteIfCut(long now, String option, int value, int effective) {
        if (value != effective) {
            listener.modelNote(now, option + " " + value + " acts as " + effective
                    + ": cut to a whole multiple of miimon " + config.miimonMs());
        }
    }

    private void poll() {
        long now = sim.now();
        for (LinkState link : links) {
            examine(link, now);
        }
        sim.at(now + config.miimonMs(), Phase.POLL, this::poll);
    }

    /** One link at one poll: ASSUMPTIONS 3 for the down wait, 4 for the up wait, 15 when no link is active. */
    private void examine(LinkState link, long now) {
        boolean carrier = link.hasCarrier();
        switch (link.view()) {
            case UP -> {
                if (!carrier && config.effectiveDowndelayMs() == 0) {
                    disable(link, now, "carrier gone");
                } else if (!carrier) {
                    setView(link, MonitorView.GOING_DOWN, now,
                            "carrier gone, waiting out downdelay " + config.effectiveDowndelayMs());
                }
            }
            case GOING_DOWN -> {
                if (carrier && selector.active() == null) {
                    enable(link, now, "carrier back before downdelay ended, no active link");
                } else if (carrier) {
                    setView(link, MonitorView.UP, now, "carrier back before downdelay ended");
                } else if (now >= link.viewSinceMs() + config.effectiveDowndelayMs()) {
                    disable(link, now, "downdelay ended");
                }
            }
            case DOWN -> {
                if (carrier && selector.active() == null) {
                    enable(link, now, "carrier back with no active link, updelay skipped");
                } else if (carrier && config.effectiveUpdelayMs() == 0) {
                    enable(link, now, "carrier back");
                } else if (carrier) {
                    setView(link, MonitorView.GOING_UP, now,
                            "carrier back, waiting out updelay " + config.effectiveUpdelayMs());
                }
            }
            case GOING_UP -> {
                if (!carrier) {
                    setView(link, MonitorView.DOWN, now, "carrier gone before updelay ended");
                } else if (now >= link.viewSinceMs() + config.effectiveUpdelayMs()) {
                    enable(link, now, "updelay ended");
                }
            }
        }
    }

    /** ASSUMPTIONS 6, and 16 when the active link goes with no other link up. */
    private void disable(LinkState link, long now, String why) {
        setView(link, MonitorView.DOWN, now, why);
        String before = selector.active();
        String after = selector.onLinkDisabled(link.name(), links);
        String reason = "active link disabled";
        if (before != null && after == null) {
            after = selector.onNoActiveLink(links);
            reason = "active link disabled, no link up or waiting";
            if (after != null) {
                LinkState waiting = LinkState.find(after, links);
                String since = "waiting since " + waiting.viewSinceMs();
                setView(waiting, MonitorView.UP, now, "enabled at once, no other link up (" + since + ")");
                reason = "active link disabled, earliest waiting link used at once";
            }
        }
        reportChange(now, before, after, reason);
    }

    /** ASSUMPTIONS 14, and 15 when no link is active. */
    private void enable(LinkState link, long now, String why) {
        setView(link, MonitorView.UP, now, why);
        String before = selector.active();
        String after = selector.onLinkEnabled(link.name(), links);
        String reason = "primary enabled, primary_reselect " + selector.reselect().name().toLowerCase(Locale.ROOT);
        if (before == null) {
            reason = "link enabled with no active link";
        }
        reportChange(now, before, after, reason);
    }

    private void setView(LinkState link, MonitorView view, long now, String why) {
        link.setView(view, now);
        listener.modelNote(now, link.name() + " " + view + ": " + why);
    }

    private void reportChange(long now, String before, String after, String why) {
        if (!Objects.equals(before, after)) {
            listener.activeChanged(now, before, after, why);
        }
    }
}
