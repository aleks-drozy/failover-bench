package bench.scenario;

/**
 * One "expect" line of a scenario file. Each refers only to what the Gateway interface exposes: the active link
 * and the probe packets (SCENARIO_FORMAT.md, Expectations).
 */
public sealed interface Expectation {

    /** The link is active after everything at that millisecond. The link is null for "none". */
    record ActiveAt(String link, long timeMs) implements Expectation {
    }

    /** The run has exactly n link changes (ASSUMPTIONS 12). */
    record Changes(int n) implements Expectation {
    }

    /** Exactly n probe packets are lost, whatever the reason. */
    record LostExactly(int n) implements Expectation {
    }

    /** At most n probe packets are lost. */
    record LostAtMost(int n) implements Expectation {
    }

    /** No link change happens after fromMs and up to and including toMs. */
    record NoChangeBetween(long fromMs, long toMs) implements Expectation {
    }
}
