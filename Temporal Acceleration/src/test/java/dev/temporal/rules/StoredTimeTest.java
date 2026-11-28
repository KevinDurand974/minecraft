package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StoredTimeTest {
    @Test void accumulationClampsAtCapacityWithoutOverflow() {
        assertEquals(Integer.MAX_VALUE, StoredTime.accumulate(Integer.MAX_VALUE - 1, 1200, Integer.MAX_VALUE));
        assertEquals(50, StoredTime.accumulate(90, 20, 50));
        assertEquals(20, StoredTime.accumulate(-100, 20, 50));
        assertEquals(0, StoredTime.accumulate(0, 0, 50));
    }

    @Test void fixedCostChargesOnlyExecutedExtras() {
        assertEquals(860, StoredTime.spend(1000, (8 - 1) * 20));
        assertEquals(0, StoredTime.spend(10, 100));
        assertEquals(100, StoredTime.spend(100, 0));
        assertEquals(0, StoredTime.spend(-1, 1));
    }

    @Test void paidWorkDoesNotDoubleChargeFreeBlocks() {
        assertEquals(4, StoredTime.paidCalls(7, 3, 100));
        assertEquals(0, StoredTime.paidCalls(3, 7, 100));
        assertEquals(2, StoredTime.paidCalls(7, 3, 2));
        assertEquals(0, StoredTime.paidCalls(1023, 0, 0));
        assertEquals(1023, StoredTime.paidCalls(1023, 0, Integer.MAX_VALUE));
    }

    @Test void paidCropSamplingIsMonotoneWithSharedSample() {
        for (int free = 100; free <= 64000; free += 100) {
            for (double sample : new double[]{0, 0.1, 0.5, 0.99999}) {
                int baseline = TickWork.randomTickCalls(free, 3, sample, 4096);
                int desired = TickWork.randomTickCalls(Math.max(free, 102400), 3, sample, 4096);
                assertEquals(desired, baseline + StoredTime.paidCalls(desired, baseline, Integer.MAX_VALUE));
            }
        }
    }
}
