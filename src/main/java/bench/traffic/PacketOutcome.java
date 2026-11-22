package bench.traffic;

/**
 * What happened to one probe packet. The reason is null when it was delivered, else one of the four constants,
 * which are checked in the order listed (ASSUMPTIONS 10).
 */
public record PacketOutcome(boolean delivered, String reason) {

    public static final String NO_ACTIVE_LINK = "NO_ACTIVE_LINK";
    public static final String CARRIER_DOWN = "CARRIER_DOWN";
    public static final String NOT_PASSING = "NOT_PASSING";
    public static final String RANDOM_LOSS = "RANDOM_LOSS";
}
