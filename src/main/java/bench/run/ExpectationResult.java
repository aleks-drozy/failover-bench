package bench.run;

import bench.scenario.Expectation;

/**
 * One expectation of a scenario after a run: whether it was met, and what the run showed, in the same words as
 * the expectation (for example "lost 28" against "lost 30").
 */
public record ExpectationResult(Expectation expectation, boolean met, String actual) {

    /** The expectation as written after "expect" in a scenario file, for example "active cell0 at 1100". */
    public String expected() {
        return switch (expectation) {
            case Expectation.ActiveAt a -> "active " + orNone(a.link()) + " at " + a.timeMs();
            case Expectation.Changes c -> "changes " + c.n();
            case Expectation.LostExactly l -> "lost " + l.n();
            case Expectation.LostAtMost l -> "lost at-most " + l.n();
            case Expectation.NoChangeBetween n -> "no-change between " + n.fromMs() + " " + n.toMs();
        };
    }

    static String orNone(String link) {
        return link == null ? "none" : link;
    }
}
