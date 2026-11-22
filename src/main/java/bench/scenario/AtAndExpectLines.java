package bench.scenario;

import bench.gateway.Injection;
import java.util.ArrayList;
import java.util.List;

/**
 * The second pass of ScenarioParser: the "at" and "expect" lines, read once the declared links, the duration and
 * the randomness are known, so each problem is reported at its own line.
 */
final class AtAndExpectLines {

    private final List<String> linkNames;
    private final long durationMs;
    private final boolean randomness;
    private final boolean pending;
    private final List<TimedInjection> injections = new ArrayList<>();
    private final List<Expectation> expectations = new ArrayList<>();
    private boolean hasLoss;

    AtAndExpectLines(List<String> linkNames, long durationMs, boolean randomness, boolean pending) {
        this.linkNames = linkNames;
        this.durationMs = durationMs;
        this.randomness = randomness;
        this.pending = pending;
    }

    void read(ScenarioLine line) {
        if (line.word(0).equals("at")) {
            readAt(line);
        } else {
            readExpect(line);
        }
    }

    List<TimedInjection> injections() {
        return List.copyOf(injections);
    }

    List<Expectation> expectations() {
        return List.copyOf(expectations);
    }

    boolean hasLoss() {
        return hasLoss;
    }

    private void readAt(ScenarioLine line) {
        line.requireShape(line.size() >= 3, "at");
        long timeMs = time(line, 1);
        Injection injection = switch (line.oneOf(2, "carrier-down", "carrier-up", "silent", "loss", "set")) {
            case "carrier-down" -> carrierDown(line);
            case "carrier-up" -> carrierUp(line);
            case "silent" -> silent(line);
            case "loss" -> loss(line);
            default -> setReselect(line);
        };
        injections.add(new TimedInjection(timeMs, injections.size(), injection));
    }

    private Injection carrierDown(ScenarioLine line) {
        line.requireShape(line.size() == 4, "at carrier-down");
        return new Injection.CarrierDown(link(line, 3));
    }

    private Injection carrierUp(ScenarioLine line) {
        boolean hasWarmup = line.size() == 6 && line.has(4, "warmup");
        line.requireShape(line.size() == 4 || hasWarmup, "at carrier-up");
        String link = link(line, 3);
        int warmupMs = hasWarmup ? line.wholeNumber(5) : 0;
        return new Injection.CarrierUp(link, warmupMs);
    }

    private Injection silent(ScenarioLine line) {
        line.requireShape(line.size() == 5, "at silent");
        String link = link(line, 3);
        return new Injection.Silent(link, line.oneOf(4, "on", "off").equals("on"));
    }

    private Injection loss(ScenarioLine line) {
        line.requireShape(line.size() == 5, "at loss");
        String link = link(line, 3);
        int percent = line.wholeNumber(4);
        if (percent > 100) {
            throw line.problem("loss percent must be 0 to 100");
        }
        if (!randomness) {
            throw line.problem("loss needs randomness yes");
        }
        hasLoss = true;
        return new Injection.Loss(link, percent);
    }

    private Injection setReselect(ScenarioLine line) {
        line.requireShape(line.size() == 5 && line.has(3, "primary_reselect"), "at set primary_reselect");
        if (!pending) {
            throw line.problem("set primary_reselect is only allowed in scenarios/pending/");
        }
        return new Injection.SetReselect(line.reselect(4));
    }

    private void readExpect(ScenarioLine line) {
        line.requireShape(line.size() >= 2, "expect");
        Expectation expectation = switch (line.oneOf(1, "active", "changes", "lost", "no-change")) {
            case "active" -> active(line);
            case "changes" -> changes(line);
            case "lost" -> lost(line);
            default -> noChange(line);
        };
        expectations.add(expectation);
    }

    private Expectation active(ScenarioLine line) {
        line.requireShape(line.size() == 5 && line.has(3, "at"), "expect active");
        String link = line.has(2, "none") ? null : link(line, 2);
        return new Expectation.ActiveAt(link, time(line, 4));
    }

    private Expectation changes(ScenarioLine line) {
        line.requireShape(line.size() == 3, "expect changes");
        return new Expectation.Changes(line.wholeNumber(2));
    }

    private Expectation lost(ScenarioLine line) {
        if (line.size() == 4 && line.has(2, "at-most")) {
            return new Expectation.LostAtMost(line.wholeNumber(3));
        }
        line.requireShape(line.size() == 3, "expect lost");
        int n = line.wholeNumber(2);
        if (randomness) {
            throw line.problem("expect lost " + n + " needs randomness no");
        }
        return new Expectation.LostExactly(n);
    }

    private Expectation noChange(ScenarioLine line) {
        line.requireShape(line.size() == 5 && line.has(2, "between"), "expect no-change between");
        long fromMs = time(line, 3);
        long toMs = time(line, 4);
        if (fromMs >= toMs) {
            throw line.problem("no-change between needs the first time before the second");
        }
        return new Expectation.NoChangeBetween(fromMs, toMs);
    }

    /** Token i as a time, which must be at most the duration. */
    private long time(ScenarioLine line, int i) {
        long timeMs = line.wholeNumber(i);
        if (timeMs > durationMs) {
            throw line.problem("time " + timeMs + " is after duration " + durationMs);
        }
        return timeMs;
    }

    /** Token i as the name of a declared link. */
    private String link(ScenarioLine line, int i) {
        String link = line.word(i);
        if (!linkNames.contains(link)) {
            throw line.problem("link " + link + " is not declared");
        }
        return link;
    }
}
