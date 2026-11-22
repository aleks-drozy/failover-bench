package bench.bond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** ASSUMPTIONS 2: delays are cut to a whole multiple of miimon, and unused with miimon 0. */
class BondConfigTest {

    @Test
    void downdelayOf250WithMiimon100ActsAs200() {
        BondConfig config = new BondConfig(100, 0, 250, "eth0", Reselect.ALWAYS);
        assertEquals(200, config.effectiveDowndelayMs());
        assertEquals(0, config.effectiveUpdelayMs());
    }

    @Test
    void updelayIsCutDownToAWholeMultipleOfMiimon() {
        assertEquals(200, new BondConfig(100, 290, 0, null, Reselect.ALWAYS).effectiveUpdelayMs());
        assertEquals(0, new BondConfig(100, 90, 0, null, Reselect.ALWAYS).effectiveUpdelayMs());
        assertEquals(300, new BondConfig(100, 300, 0, null, Reselect.ALWAYS).effectiveUpdelayMs());
    }

    @Test
    void miimonZeroLeavesBothDelaysUnused() {
        BondConfig config = new BondConfig(0, 290, 250, "eth0", Reselect.BETTER);
        assertEquals(0, config.effectiveUpdelayMs());
        assertEquals(0, config.effectiveDowndelayMs());
    }

    @Test
    void negativeTimesAndAMissingPolicyAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BondConfig(-1, 0, 0, null, Reselect.ALWAYS));
        assertThrows(IllegalArgumentException.class, () -> new BondConfig(100, -1, 0, null, Reselect.ALWAYS));
        assertThrows(IllegalArgumentException.class, () -> new BondConfig(100, 0, -1, null, Reselect.ALWAYS));
        assertThrows(NullPointerException.class, () -> new BondConfig(100, 0, 0, null, null));
    }
}
