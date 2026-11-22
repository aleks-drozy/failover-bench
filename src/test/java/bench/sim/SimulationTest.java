package bench.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SimulationTest {

    @Test
    void equalTimeEventsRunInPhaseThenInsertionOrder() {
        Simulation sim = new Simulation(42);
        List<String> ran = new ArrayList<>();
        sim.at(10, Phase.PACKET, () -> ran.add("packet"));
        sim.at(10, Phase.INJECT, () -> ran.add("inject 1"));
        sim.at(10, Phase.POLL, () -> ran.add("poll"));
        sim.at(10, Phase.INJECT, () -> ran.add("inject 2"));
        sim.at(5, Phase.PACKET, () -> ran.add("earlier packet"));
        sim.runUntil(10);
        assertEquals(List.of("earlier packet", "inject 1", "inject 2", "poll", "packet"), ran);
    }

    @Test
    void schedulingInThePastThrows() {
        Simulation sim = new Simulation(42);
        List<String> ran = new ArrayList<>();
        sim.at(50, Phase.POLL, () -> {
            assertThrows(IllegalArgumentException.class, () -> sim.at(50, Phase.INJECT, () -> ran.add("no")));
            assertThrows(IllegalArgumentException.class, () -> sim.at(49, Phase.PACKET, () -> ran.add("no")));
            sim.at(50, Phase.POLL, () -> ran.add("same phase, later"));
            sim.at(50, Phase.PACKET, () -> ran.add("later phase"));
        });
        sim.runUntil(100);
        assertEquals(List.of("same phase, later", "later phase"), ran);
        assertThrows(IllegalArgumentException.class, () -> sim.at(99, Phase.INJECT, () -> ran.add("no")));
        sim.at(100, Phase.INJECT, () -> ran.add("at the clock"));
        sim.runUntil(100);
        assertEquals(List.of("same phase, later", "later phase", "at the clock"), ran);
    }

    @Test
    void nowNeverDecreases() {
        Simulation sim = new Simulation(42);
        List<Long> seen = new ArrayList<>();
        sim.at(30, Phase.PACKET, () -> seen.add(sim.now()));
        sim.at(10, Phase.POLL, () -> {
            seen.add(sim.now());
            sim.at(20, Phase.INJECT, () -> seen.add(sim.now()));
        });
        sim.runUntil(40);
        assertEquals(List.of(10L, 20L, 30L), seen);
        assertEquals(40, sim.now());
        assertThrows(IllegalArgumentException.class, () -> sim.runUntil(39));
        assertEquals(40, sim.now());
    }

    @Test
    void runUntilIncludesEndMsAndLeavesLaterEventsQueued() {
        Simulation sim = new Simulation(7);
        List<Long> ran = new ArrayList<>();
        sim.at(100, Phase.PACKET, () -> ran.add(100L));
        sim.at(101, Phase.INJECT, () -> ran.add(101L));
        sim.runUntil(100);
        assertEquals(List.of(100L), ran);
        assertEquals(100, sim.now());
        sim.runUntil(200);
        assertEquals(List.of(100L, 101L), ran);
        assertEquals(200, sim.now());
        assertSame(sim.random(), sim.random());
        assertEquals(new Simulation(7).random().nextDouble(), sim.random().nextDouble());
    }
}
