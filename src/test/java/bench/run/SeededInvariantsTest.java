package bench.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bench.bond.BondConfig;
import bench.bond.Reselect;
import bench.gateway.Gateway;
import bench.gateway.Injection;
import bench.link.Duplex;
import bench.link.LinkSpec;
import bench.scenario.Scenario;
import bench.scenario.TimedInjection;
import bench.sim.Simulation;
import bench.traffic.PacketOutcome;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * Seeded invariants (build spec section 11): 200 schedules of random injections on three links over 10,000 ms, with
 * options from small fixed sets, each drawn by java.util.Random from its own seed. This is not property-based
 * testing: there is no shrinking and no generator library. The printed line gives the number of runs and how many
 * of them lost packets to random loss.
 */
class SeededInvariantsTest {

    private static final int RUNS = 200;
    private static final int DURATION = 10_000;

    @Test
    void noViolationFoundInTheSeededRuns() {
        int withRandomLoss = 0;
        for (long seed = 1; seed <= RUNS; seed++) {
            Scenario scenario = schedule(new Random(seed));
            RunResult result = Runner.run(scenario, seed, Runner::bondingGateway);
            String where = "seed " + seed + ": ";
            assertEquals(result.sent(), result.delivered() + result.lost(), where + "sent is not delivered plus lost");
            long last = 0;
            for (String line : result.eventLog().subList(0, result.eventLog().size() - 1)) {
                long time = Long.parseLong(line.substring(0, line.indexOf(' ')));
                assertTrue(time >= last, where + "event time goes back at " + line);
                last = time;
            }
            checkActiveLink(scenario, result, where);
            boolean random = result.lossRuns().stream().anyMatch(run -> run.reason().equals(PacketOutcome.RANDOM_LOSS));
            withRandomLoss += random ? 1 : 0;
        }
        System.out.println("SeededInvariantsTest: no violation found in " + RUNS + " seeded runs ("
                + withRandomLoss + " of them lost packets to random loss)");
    }

    /**
     * One active link at a time: every change starts from the link the first choice or the previous change left
     * active. With miimon above 0, the active link has carrier down for at most effective downdelay plus miimon
     * milliseconds in a row, counted against the carrier the schedule sets.
     */
    private static void checkActiveLink(Scenario scenario, RunResult result, String where) {
        Gateway fresh = Runner.bondingGateway(scenario);
        fresh.start(new Simulation(0), new EventLog());
        String active = fresh.activeLink().orElse(null);
        TreeMap<String, Boolean> carrier = new TreeMap<>();
        scenario.links().forEach(link -> carrier.put(link.name(), link.carrierAtStart()));
        BondConfig config = scenario.config();
        int limit = config.miimonMs() == 0 ? DURATION + 1 : config.effectiveDowndelayMs() + config.miimonMs();
        int next = 0;
        int change = 0;
        int downFor = 0;
        for (long t = 0; t <= DURATION; t++) {
            for (; next < scenario.injections().size() && scenario.injections().get(next).timeMs() == t; next++) {
                switch (scenario.injections().get(next).injection()) {
                    case Injection.CarrierDown down -> carrier.put(down.link(), false);
                    case Injection.CarrierUp up -> carrier.put(up.link(), true);
                    default -> {
                    }
                }
            }
            String before = active;
            for (; change < result.changes().size() && result.changes().get(change).timeMs() == t; change++) {
                ChangeEvent event = result.changes().get(change);
                assertEquals(active, event.from(), where + "the change at " + t + " is not from the active link");
                active = event.to();
            }
            boolean down = active != null && !carrier.get(active);
            downFor = down ? (active.equals(before) ? downFor + 1 : 1) : 0;
            assertTrue(downFor <= limit, where + active + " has had no carrier for over " + limit + " ms at " + t);
        }
    }

    /** Options from small fixed sets, links with carrier up three times in four, 5 to 24 injections in time order. */
    private static Scenario schedule(Random random) {
        int[] delays = {0, 90, 200, 250};
        String primary = new String[] {null, "eth0", "cell1"}[random.nextInt(3)];
        BondConfig config = new BondConfig(new int[] {0, 50, 100}[random.nextInt(3)], delays[random.nextInt(4)],
                delays[random.nextInt(4)], primary, Reselect.values()[random.nextInt(3)]);
        List<LinkSpec> links = List.of(new LinkSpec("eth0", 1000, Duplex.FULL, random.nextInt(4) > 0, "eth0"),
                new LinkSpec("cell0", 50, Duplex.FULL, random.nextInt(4) > 0, "cell0"),
                new LinkSpec("cell1", 50, Duplex.HALF, random.nextInt(4) > 0, "cell1"));
        boolean loss = random.nextBoolean();
        int[] times = random.ints(5 + random.nextInt(20), 0, DURATION + 1).sorted().toArray();
        List<TimedInjection> injections = new ArrayList<>();
        for (int i = 0; i < times.length; i++) {
            String link = links.get(random.nextInt(3)).name();
            Injection injection = switch (random.nextInt(loss ? 6 : 5)) {
                case 0, 1 -> new Injection.CarrierDown(link);
                case 2, 3 -> new Injection.CarrierUp(link, random.nextInt(2) * 300);
                case 4 -> new Injection.Silent(link, random.nextBoolean());
                default -> new Injection.Loss(link, random.nextInt(3) * 25);
            };
            injections.add(new TimedInjection(times[i], i, injection));
        }
        return new Scenario("seeded", "A seeded schedule.", DURATION, loss, config, 10, links, injections, List.of(),
                null);
    }
}
