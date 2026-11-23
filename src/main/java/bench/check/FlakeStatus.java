package bench.check;

/** STABLE: the same event log in every same-seed run, and every expectation met. */
public enum FlakeStatus { STABLE, FAILING, FLAKY }
