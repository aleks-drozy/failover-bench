package bench.gateway;

import bench.bond.Reselect;

/** Something a scenario does to the system under test at a given time (the "at" lines of a scenario file). */
public sealed interface Injection {

    record CarrierDown(String link) implements Injection {
    }

    record CarrierUp(String link, int warmupMs) implements Injection {
    }

    record Silent(String link, boolean on) implements Injection {
    }

    record Loss(String link, double percent) implements Injection {
    }

    record SetReselect(Reselect value) implements Injection {
    }
}
