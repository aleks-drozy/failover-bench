package bench.scenario;

import bench.gateway.Injection;

/**
 * One "at" line of a scenario file. The file order is the line's place among the file's "at" lines, from 0. The
 * parser lists injections in file order, Runner schedules them in list order, and the Simulation runs events of the
 * same time and phase in the order they were scheduled, so injections at the same millisecond run in file order
 * (ASSUMPTIONS 5). No code reads fileOrder for that: it is kept because spec section 6 names it, and it shows the
 * order in a test failure.
 */
public record TimedInjection(long timeMs, int fileOrder, Injection injection) {
}
