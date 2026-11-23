package bench.run;

import bench.gateway.GatewayListener;
import bench.gateway.Injection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * The event log of one run, kept in memory, one line per event in the order the events run (docs/BUILD_PLAN.md,
 * M5): the first choice of active link at t=0, injections, model notes, active link changes, lost packets, then one
 * summary line. Fields are joined by single spaces and times are whole milliseconds. It listens to the gateway for
 * notes and changes.
 */
public final class EventLog implements GatewayListener {

    private final List<String> lines = new ArrayList<>();
    private final List<ChangeEvent> changes = new ArrayList<>();

    /** SHA-256 over the lines joined with a line feed and encoded UTF-8, as 64 lower-case hex characters. */
    public static String sha256(List<String> lines) {
        byte[] bytes = String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every JDK has SHA-256", e);
        }
    }

    /** The injection in the words of its "at" line, without "at" and the time, for example "carrier-down eth0". */
    static String words(Injection injection) {
        return switch (injection) {
            case Injection.CarrierDown down -> "carrier-down " + down.link();
            case Injection.CarrierUp up when up.warmupMs() > 0 -> "carrier-up " + up.link() + " warmup "
                    + up.warmupMs();
            case Injection.CarrierUp up -> "carrier-up " + up.link();
            case Injection.Silent silent -> "silent " + silent.link() + (silent.on() ? " on" : " off");
            case Injection.Loss loss -> "loss " + loss.link() + " " + percent(loss.percent());
            case Injection.SetReselect set -> "set primary_reselect " + set.value().name().toLowerCase(Locale.ROOT);
        };
    }

    /** The link in use, or "none", as the log and the expectation texts write it. */
    static String orNone(String link) {
        return link == null ? "none" : link;
    }

    /** The gateway's first choice at t=0 (ASSUMPTIONS 8), so the hash covers it even in a run with no change. */
    void start(long t, String active) {
        lines.add(t + " start active " + orNone(active));
    }

    void inject(long t, Injection injection) {
        lines.add(t + " inject " + words(injection));
    }

    void lost(long t, String reason) {
        lines.add(t + " lost " + reason);
    }

    void end(int sent, int delivered, int lost) {
        lines.add("end sent " + sent + " delivered " + delivered + " lost " + lost + " changes " + changes.size());
    }

    @Override
    public void modelNote(long t, String text) {
        lines.add(t + " note " + text);
    }

    @Override
    public void activeChanged(long t, String from, String to, String why) {
        changes.add(new ChangeEvent(t, from, to, why));
        lines.add(t + " active " + orNone(from) + " " + orNone(to) + " " + why);
    }

    List<String> lines() {
        return List.copyOf(lines);
    }

    List<ChangeEvent> changes() {
        return List.copyOf(changes);
    }

    /** The parser stores whole percents only, so 30.0 is logged as 30, as it was written. */
    private static String percent(double value) {
        return Long.toString(Math.round(value));
    }
}
