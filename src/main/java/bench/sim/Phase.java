package bench.sim;

/** The kinds of event within one millisecond, declared in the order they run there (ASSUMPTIONS 5). */
public enum Phase {
    INJECT,
    POLL,
    PACKET
}
