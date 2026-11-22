package bench.scenario;

import bench.gateway.Injection;

/**
 * One "at" line of a scenario file. The file order is the line's place among the file's "at" lines, from 0, so
 * injections at the same millisecond can run in file order (ASSUMPTIONS 5).
 */
public record TimedInjection(long timeMs, int fileOrder, Injection injection) {
}
