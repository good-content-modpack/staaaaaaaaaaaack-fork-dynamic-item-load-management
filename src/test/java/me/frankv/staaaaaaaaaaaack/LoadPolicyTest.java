package me.frankv.staaaaaaaaaaaack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadPolicyTest {
    private final LoadPolicy load = new LoadPolicy();

    @Test void repeatedPreflightVetoDoesNotStarveLaterCandidates() {
        sample(216, 60, 15);
        assertTrue(load.permitExpiry(100)); // first crowded chunk has a merge partner
        load.expiryVetoed();
        assertFalse(load.permitExpiry(100)); // budget is still one preflight this tick
        sample(1, 60, 15);
        assertFalse(load.permitExpiry(100)); // rotate past the repeatedly vetoed candidate
        assertTrue(load.permitExpiry(100));  // later crowded chunk can expire now
        assertFalse(load.permitExpiry(100));
    }

    private void sample(int ticks, int serverMs, int itemsMs) {
        for (int i = 0; i < ticks; i++) load.sample(serverMs * 1_000_000L, itemsMs * 1_000_000L);
    }

    @Test void neitherUnrelatedLagNorExpensiveHealthyTicksCauseLoss() {
        sample(6000, 90, 1);
        assertFalse(load.merging());
        sample(20, 20, 1);
        sample(6000, 40, 30);
        assertFalse(load.merging());
        assertFalse(load.permitExpiry(5000));
    }

    @Test void spikeDoesNotActivateMerging() {
        sample(1, 2000, 1000);
        assertFalse(load.merging());
        for (int i = 0; i < 100; i++) {
            sample(1, 10, 0);
            assertFalse(load.merging(), "transient spike enabled merging after sample " + i);
            assertFalse(load.permitExpiry(100));
        }
    }

    @Test void requireConsolidationFirstAndRestartWaitAfterEachMerge() {
        sample(115, 60, 15);
        assertFalse(load.merging());
        assertFalse(load.permitExpiry(100));
        sample(1, 60, 15);
        assertTrue(load.merging());
        assertFalse(load.permitExpiry(100));
        sample(99, 60, 15);
        assertFalse(load.permitExpiry(100));
        sample(1, 60, 15);
        assertTrue(load.permitExpiry(100));
        for (int i = 0; i < 50; i++) {
            load.merged();
            sample(99, 60, 15);
            assertFalse(load.permitExpiry(100));
        }
        sample(1, 60, 15);
        assertTrue(load.permitExpiry(100));
        load.merged();
        sample(1, 60, 15);
        assertFalse(load.permitExpiry(100));
    }

    @Test void expiryIsLocalRateLimitedAndStopsWhenRollingPressureClears() {
        sample(300, 60, 10);
        assertFalse(load.permitExpiry(15));
        assertTrue(load.permitExpiry(16));
        assertFalse(load.permitExpiry(100));
        sample(1, 60, 10);
        assertTrue(load.permitExpiry(100));
        sample(20, 60, 1);
        assertFalse(load.merging());
        assertFalse(load.permitExpiry(100));
    }
}
