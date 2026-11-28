package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AccelerationRangeTest {
    @Test
    void firstUseStartsAtMinimum() {
        var range = new AccelerationRange(2, 256);
        assertEquals(2, range.nextMultiplier(1));
        assertEquals(2, range.nextMultiplier(0));
    }

    @Test
    void subsequentUsesDoubleAndSaturate() {
        var range = new AccelerationRange(2, 8);
        assertEquals(4, range.nextMultiplier(2));
        assertEquals(8, range.nextMultiplier(4));
        assertEquals(8, range.nextMultiplier(8));
        assertEquals(8, range.nextMultiplier(10));
    }

    @Test
    void reversedBoundsBecomeFixedSpeed() {
        var range = new AccelerationRange(16, 2);
        assertEquals(16, range.maximum());
        assertEquals(16, range.nextMultiplier(1));
        assertEquals(16, range.nextMultiplier(16));
    }

    @Test
    void clampsStaleOrOverflowingValues() {
        var range = new AccelerationRange(4, 32);
        assertEquals(8, range.nextMultiplier(2));
        assertEquals(32, range.nextMultiplier(Integer.MAX_VALUE));
    }

    @Test
    void callsDoNotShareTargetState() {
        var range = new AccelerationRange(2, 256);
        int firstTarget = range.nextMultiplier(range.nextMultiplier(1));
        int secondTarget = range.nextMultiplier(1);
        assertEquals(4, firstTarget);
        assertEquals(2, secondTarget);
    }

    @Test
    void reservoirCanReach1024OnlyWhenConfiguredToAllowIt() {
        var range = new AccelerationRange(2, 1024);
        int current = 1;
        for (int expected : new int[] {2, 4, 8, 16, 32, 64, 128, 256, 512, 1024}) {
            current = range.nextMultiplier(current);
            assertEquals(expected, current);
        }
        assertEquals(1024, range.nextMultiplier(current));
        assertEquals(256, new AccelerationRange(2, 256).nextMultiplier(256));
    }

    @Test
    void capacityDefaultIsThirtyDaysButTechnicalLimitIsSigned32Bit() {
        assertEquals(51_840_000, AccelerationLimits.DEFAULT_RESERVOIR_CAPACITY_TICKS);
        assertEquals(Integer.MAX_VALUE, AccelerationLimits.MAX_RESERVOIR_TICKS);
        assertEquals(16, AccelerationLimits.MAX_BLOCK_RADIUS);
        assertEquals(128_000, AccelerationLimits.DEFAULT_MAX_BLOCK_SPEED_PERCENT);
        assertEquals(128_000, AccelerationLimits.MAX_BLOCK_SPEED_PERCENT);
    }

    @Test
    void rejectsOutOfBoundsSettings() {
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(1, 256));
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(2, 1));
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(2, 1_025));
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(2, 10));
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(3, 256));
        assertThrows(IllegalArgumentException.class, () -> new AccelerationRange(1_025, 1_025));
    }
}
