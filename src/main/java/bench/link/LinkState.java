package bench.link;

import java.util.List;

/**
 * One link during a run: its declaration, what the scenario has done to it, and the view of the MII monitor. A
 * new state is the link at the initial enslave (ASSUMPTIONS 8): carrier as declared, view UP with carrier and
 * DOWN without, passing from 0, not silent and no random loss.
 */
public final class LinkState {

    private final LinkSpec spec;
    private boolean carrier;
    private long passingFromMs;
    private boolean silent;
    private double lossPercent;
    private MonitorView view;
    private long viewSinceMs;

    public LinkState(LinkSpec spec) {
        this.spec = spec;
        this.carrier = spec.carrierAtStart();
        this.view = carrier ? MonitorView.UP : MonitorView.DOWN;
    }

    public LinkSpec spec() {
        return spec;
    }

    public String name() {
        return spec.name();
    }

    public boolean hasCarrier() {
        return carrier;
    }

    public void setCarrier(boolean carrier) {
        this.carrier = carrier;
    }

    /** The first millisecond the link passes traffic after a carrier-up and its warm-up (ASSUMPTIONS 9). */
    public long passingFromMs() {
        return passingFromMs;
    }

    public void setPassingFromMs(long passingFromMs) {
        this.passingFromMs = passingFromMs;
    }

    public boolean isSilent() {
        return silent;
    }

    public void setSilent(boolean silent) {
        this.silent = silent;
    }

    public double lossPercent() {
        return lossPercent;
    }

    public void setLossPercent(double lossPercent) {
        this.lossPercent = lossPercent;
    }

    public MonitorView view() {
        return view;
    }

    /** When the current view began. For GOING_DOWN and GOING_UP this is the poll that started the wait. */
    public long viewSinceMs() {
        return viewSinceMs;
    }

    public void setView(MonitorView view, long sinceMs) {
        this.view = view;
        this.viewSinceMs = sinceMs;
    }

    /** The link with this name among the given links. */
    public static LinkState find(String name, List<LinkState> links) {
        for (LinkState link : links) {
            if (link.name().equals(name)) {
                return link;
            }
        }
        throw new IllegalArgumentException("no link named " + name);
    }
}
