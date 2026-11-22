package bench.gateway;

/** Receives what a gateway reports during a run. A link name is null for no active link. */
public interface GatewayListener {

    void activeChanged(long t, String from, String to, String why);

    void modelNote(long t, String text);
}
