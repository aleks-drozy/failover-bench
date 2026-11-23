package bench.check;

/** One scenario in a flakecheck. The reason is empty for a STABLE row; lost is the range over the runs. */
public record FlakeRow(String scenario, boolean randomness, FlakeStatus status, String reason, String replayCommand,
        int minLost, int maxLost) {
}
