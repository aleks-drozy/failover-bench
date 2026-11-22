package bench.link;

/** One link as a scenario declares it. The label is the plain words the timeline uses for it. */
public record LinkSpec(String name, int speedMbps, Duplex duplex, boolean carrierAtStart, String label) {
}
