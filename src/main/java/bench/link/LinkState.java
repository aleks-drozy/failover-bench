package bench.link;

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
    private long waitStartMs;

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
    public long waitStartMs() {
        return waitStartMs;
    }

    public void setView(MonitorView view, long waitStartMs) {
        this.view = view;
        this.waitStartMs = waitStartMs;
    }
}
