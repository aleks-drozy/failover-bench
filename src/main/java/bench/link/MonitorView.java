package bench.link;

/**
 * What the MII monitor believes about a link (the terms in ASSUMPTIONS.md). GOING_DOWN is still enabled and waits
 * out downdelay; GOING_UP is still disabled and waits out updelay.
 */
public enum MonitorView {
    UP,
    GOING_DOWN,
    DOWN,
    GOING_UP
}
