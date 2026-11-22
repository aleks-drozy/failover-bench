package bench.traffic;

/**
 * Consecutive lost probe packets with one reason: the first and last lost packet's times and how many were lost.
 * A delivered packet or a lost packet with another reason starts a new run.
 */
public record LossRun(long fromMs, long toMs, int packets, String reason) {
}
