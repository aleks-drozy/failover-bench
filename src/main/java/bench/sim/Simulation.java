package bench.sim;

import java.util.Comparator;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * Virtual clock and ordered event queue for one run. Time moves only when {@link #runUntil(long)} takes the next
 * event. Events run in (time, phase, insertion sequence) order, which gives the order within one millisecond of
 * ASSUMPTIONS 5.
 */
public final class Simulation {

    private record Event(long timeMs, Phase phase, long sequence, Runnable action) {
    }

    private final PriorityQueue<Event> queue = new PriorityQueue<>(Comparator.comparingLong(Event::timeMs)
            .thenComparing(Event::phase)
            .thenComparingLong(Event::sequence));
    private final Random random;
    private long now;
    private Phase lastPhase;
    private long nextSequence;

    /** The clock starts at 0. The seed makes the one random generator of the run (ASSUMPTIONS 11). */
    public Simulation(long seed) {
        random = new Random(seed);
    }

    public long now() {
        return now;
    }

    /** The only random generator of the run. Every call returns the same instance. */
    public Random random() {
        return random;
    }

    /**
     * Schedules an action. Throws IllegalArgumentException when (time, phase) comes before the last event run, so
     * the clock never goes back. The same time and phase as the event running now is allowed: it runs after it.
     */
    public void at(long timeMs, Phase phase, Runnable action) {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(action, "action");
        boolean earlierTime = timeMs < now;
        boolean earlierPhase = timeMs == now && lastPhase != null && phase.compareTo(lastPhase) < 0;
        if (earlierTime || earlierPhase) {
            throw new IllegalArgumentException("cannot schedule " + phase + " at " + timeMs + ": the clock is at "
                    + now + " and has run " + lastPhase);
        }
        queue.add(new Event(timeMs, phase, nextSequence, action));
        nextSequence++;
    }

    /** Runs every event at or before endMs, including events scheduled while running, then sets the clock there. */
    public void runUntil(long endMs) {
        if (endMs < now) {
            throw new IllegalArgumentException("cannot run back to " + endMs + ": the clock is at " + now);
        }
        while (!queue.isEmpty() && queue.peek().timeMs() <= endMs) {
            Event next = queue.poll();
            now = next.timeMs();
            lastPhase = next.phase();
            next.action().run();
        }
        if (now < endMs) {
            now = endMs;
            lastPhase = null;
        }
    }
}
