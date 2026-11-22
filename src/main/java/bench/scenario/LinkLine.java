package bench.scenario;

import bench.link.Duplex;
import bench.link.LinkSpec;

/** Reads one line "link NAME speed MBPS duplex full|half [carrier up|down] [label WORDS...]". */
final class LinkLine {

    private LinkLine() {
    }

    /** Without a carrier part the link starts with carrier up. Without a label, the label is the link name. */
    static LinkSpec read(ScenarioLine line) {
        int size = line.size();
        boolean hasCarrier = size >= 8 && line.has(6, "carrier");
        int labelAt = hasCarrier ? 8 : 6;
        boolean hasLabel = size >= labelAt + 2 && line.has(labelAt, "label");
        boolean wellFormed = size >= 6 && line.has(2, "speed") && line.has(4, "duplex");
        line.requireShape(wellFormed && (hasLabel || size == labelAt), "link");
        String name = line.word(1);
        if (name.equals("none")) {
            throw line.problem("link name none is reserved");
        }
        int speedMbps = line.aboveZero(3, "speed");
        Duplex duplex = line.oneOf(5, "full", "half").equals("full") ? Duplex.FULL : Duplex.HALF;
        boolean carrierUp = !hasCarrier || line.oneOf(7, "up", "down").equals("up");
        String label = hasLabel ? line.rest(labelAt + 1) : name;
        return new LinkSpec(name, speedMbps, duplex, carrierUp, label);
    }
}
