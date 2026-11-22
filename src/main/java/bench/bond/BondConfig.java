package bench.bond;

import java.util.Objects;

/**
 * The bond options of one scenario, times in milliseconds. The primary is null when there is none
 * (ASSUMPTIONS 20).
 */
public record BondConfig(int miimonMs, int updelayMs, int downdelayMs, String primary, Reselect reselect) {

    public BondConfig {
        if (miimonMs < 0 || updelayMs < 0 || downdelayMs < 0) {
            throw new IllegalArgumentException("miimon, updelay and downdelay must be 0 or more");
        }
        Objects.requireNonNull(reselect, "reselect");
    }

    /** The updelay cut to a whole multiple of miimon (ASSUMPTIONS 2). 0 with miimon 0, where it is unused. */
    public int effectiveUpdelayMs() {
        return cutToMiimon(updelayMs);
    }

    /** The downdelay cut to a whole multiple of miimon (ASSUMPTIONS 2). 0 with miimon 0, where it is unused. */
    public int effectiveDowndelayMs() {
        return cutToMiimon(downdelayMs);
    }

    private int cutToMiimon(int delayMs) {
        if (miimonMs == 0) {
            return 0;
        }
        return delayMs / miimonMs * miimonMs;
    }
}
