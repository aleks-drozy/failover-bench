package bench.scenario;

import bench.bond.BondConfig;
import bench.link.LinkSpec;
import java.nio.file.Path;
import java.util.List;

/**
 * One parsed scenario file. Links are in declaration order, injections and expectations in file order. The file
 * is the path the parser was given.
 */
public record Scenario(String name, String story, long durationMs, boolean randomness, BondConfig config,
        int probeEveryMs, List<LinkSpec> links, List<TimedInjection> injections, List<Expectation> expectations,
        Path file) {
}
