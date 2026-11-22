package bench.bond;

/** The primary_reselect policy: when a returning primary takes over again (rules R08 to R10). */
public enum Reselect {
    ALWAYS,
    BETTER,
    FAILURE
}
