package bench.scenario;

import bench.bond.Reselect;
import java.util.Arrays;
import java.util.Locale;

/** One directive line split into its tokens, with the checks that every directive shares. Each check throws. */
final class ScenarioLine {

    private final String file;
    private final int lineNumber;
    private final String[] tokens;

    /** The text must already be trimmed and not blank. Runs of spaces count as one separator. */
    ScenarioLine(String file, int lineNumber, String text) {
        this.file = file;
        this.lineNumber = lineNumber;
        this.tokens = text.split(" +");
    }

    int size() {
        return tokens.length;
    }

    String word(int i) {
        return tokens[i];
    }

    /** True when token i exists and equals the word. */
    boolean has(int i, String word) {
        return i < tokens.length && tokens[i].equals(word);
    }

    /** The tokens from index from to the end, joined by single spaces (a story or a label). */
    String rest(int from) {
        return String.join(" ", Arrays.asList(tokens).subList(from, tokens.length));
    }

    ScenarioException problem(String message) {
        return new ScenarioException(file, lineNumber, message);
    }

    /** Fails with "malformed <directive> line" when the tokens do not have the directive's shape. */
    void requireShape(boolean wellFormed, String directive) {
        if (!wellFormed) {
            throw problem("malformed " + directive + " line");
        }
    }

    /**
     * Token i as a whole number: one to nine of the digits 0 to 9, no sign and no point. More than nine digits is
     * refused with the same message, so every value fits an int.
     */
    int wholeNumber(int i) {
        if (!tokens[i].matches("[0-9]{1,9}")) {
            throw problem("not a whole number: " + tokens[i]);
        }
        return Integer.parseInt(tokens[i]);
    }

    /** Token i as a whole number above 0, for duration, probe every and speed. */
    int aboveZero(int i, String what) {
        int value = wholeNumber(i);
        if (value == 0) {
            throw problem(what + " must be above 0");
        }
        return value;
    }

    /** Token i, which must be one of the allowed words. */
    String oneOf(int i, String... allowed) {
        for (String value : allowed) {
            if (value.equals(tokens[i])) {
                return value;
            }
        }
        throw problem(tokens[i] + " is not one of: " + String.join(" ", allowed));
    }

    /** Token i as a primary_reselect policy. */
    Reselect reselect(int i) {
        return Reselect.valueOf(oneOf(i, "always", "better", "failure").toUpperCase(Locale.ROOT));
    }
}
