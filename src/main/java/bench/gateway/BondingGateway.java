package bench.gateway;

import bench.bond.ActiveBackupSelector;
import bench.bond.BondConfig;
import bench.bond.MiiMonitor;
import bench.link.LinkSpec;
import bench.link.LinkState;
import bench.sim.Simulation;
import bench.traffic.PacketOutcome;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The model of an active-backup bond behind the Gateway boundary: the links of one scenario, the selector that
 * picks the active link and the MII monitor that watches carrier. One gateway serves one run.
 */
public final class BondingGateway implements Gateway {

    private final BondConfig config;
    private final List<LinkState> links = new ArrayList<>();
    private final ActiveBackupSelector selector;
    private Simulation sim;
    private GatewayListener listener;

    /** The links in declaration order. */
    public BondingGateway(BondConfig config, List<LinkSpec> specs) {
        this.config = Objects.requireNonNull(config, "config");
        for (LinkSpec spec : specs) {
            links.add(new LinkState(spec));
        }
        selector = new ActiveBackupSelector(config);
    }

    /** Called at t=0: the initial enslave (ASSUMPTIONS 8, rule R12), then the monitor schedules its polls. */
    @Override
    public void start(Simulation sim, GatewayListener listener) {
        if (this.sim != null) {
            throw new IllegalStateException("a gateway serves one run and this one is already started");
        }
        this.sim = Objects.requireNonNull(sim, "sim");
        this.listener = Objects.requireNonNull(listener, "listener");
        selector.initialActive(links);
        new MiiMonitor(config, sim, links, selector, listener).start();
    }

    /**
     * Applies one scenario injection at the current time (ASSUMPTIONS 9 and 11). A carrier change only moves the
     * carrier: the monitor acts on it at its next poll.
     */
    @Override
    public void inject(Injection injection) {
        requireStarted();
        switch (injection) {
            case Injection.CarrierDown down -> find(down.link()).setCarrier(false);
            case Injection.CarrierUp up -> carrierUp(find(up.link()), up.warmupMs());
            case Injection.Silent silent -> find(silent.link()).setSilent(silent.on());
            case Injection.Loss loss -> find(loss.link()).setLossPercent(loss.percent());
            case Injection.SetReselect set -> storeReselect(set);
        }
    }

    @Override
    public Optional<String> activeLink() {
        return Optional.ofNullable(selector.active());
    }

    /**
     * One probe packet (ASSUMPTIONS 10 and 11). The first check that fails gives the reason. Only a packet that
     * passes the first three checks, on a link with a loss percent above 0, draws from the run's generator.
     */
    @Override
    public PacketOutcome send(long nowMs) {
        requireStarted();
        String active = selector.active();
        if (active == null) {
            return lost(PacketOutcome.NO_ACTIVE_LINK);
        }
        LinkState link = find(active);
        if (!link.hasCarrier()) {
            return lost(PacketOutcome.CARRIER_DOWN);
        }
        if (nowMs < link.passingFromMs() || link.isSilent()) {
            return lost(PacketOutcome.NOT_PASSING);
        }
        if (link.lossPercent() > 0 && sim.random().nextDouble() * 100 < link.lossPercent()) {
            return lost(PacketOutcome.RANDOM_LOSS);
        }
        return new PacketOutcome(true, null);
    }

    /** A carrier-up on a link that already has carrier changes nothing, its warm-up included (ASSUMPTIONS 9). */
    private void carrierUp(LinkState link, int warmupMs) {
        if (!link.hasCarrier()) {
            link.setCarrier(true);
            link.setPassingFromMs(sim.now() + warmupMs);
        }
    }

    /** Stores the policy only. The immediate choice of rule R18 is the hand-written extension (ASSUMPTIONS 18). */
    private void storeReselect(Injection.SetReselect set) {
        selector.setReselect(set.value());
        String policy = set.value().name().toLowerCase(Locale.ROOT);
        listener.modelNote(sim.now(), "primary_reselect " + policy + " stored, no new choice made (R18 not built)");
    }

    private LinkState find(String name) {
        for (LinkState link : links) {
            if (link.name().equals(name)) {
                return link;
            }
        }
        throw new IllegalArgumentException("no link named " + name);
    }

    private void requireStarted() {
        if (sim == null) {
            throw new IllegalStateException("start the gateway before using it");
        }
    }

    private static PacketOutcome lost(String reason) {
        return new PacketOutcome(false, reason);
    }
}
