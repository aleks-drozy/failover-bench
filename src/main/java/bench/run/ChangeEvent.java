package bench.run;

/** One change of the active link reported by the gateway. A link name is null for no active link. */
public record ChangeEvent(long timeMs, String from, String to, String why) {
}
