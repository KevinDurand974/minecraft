package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class TickWorkTest {
    @Test
    void overlappingSourcesAddTotalPercentages() {
        assertEquals(400, TickWork.addSpeedPercent(200, 200, 32_000));
        assertEquals(1600, TickWork.addSpeedPercent(800, 800, 32_000));
        assertEquals(600, TickWork.addSpeedPercent(200, 400, 32_000));
        assertEquals(350, TickWork.addSpeedPercent(150, 200, 32_000));
    }

    @Test
    void accumulatorStartsAtZeroAndNormalTickIsSubtractedOnce() {
        int speed = TickWork.addSpeedPercent(0, 200, 32_000);
        assertEquals(200, speed);
        speed = TickWork.addSpeedPercent(speed, 400, 32_000);
        assertEquals(600, speed);
        assertEquals(5, TickWork.machineTickCalls(speed, 100, 0));
        assertEquals(5, TickWork.randomTickCalls(speed, 4096, 0.5, 100));
    }

    @Test
    void configuredAndAbsoluteCapsApplyWithoutOverflowEvenToTheFirstSource() {
        assertEquals(400, TickWork.addSpeedPercent(0, 800, 400));
        assertEquals(32_000, TickWork.addSpeedPercent(32_000, 32_000, 32_000));
        assertEquals(64_000, TickWork.addSpeedPercent(32_000, 32_000, 64_000));
        assertEquals(128_000, TickWork.addSpeedPercent(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(0, TickWork.machineTickCalls(TickWork.addSpeedPercent(800, 800, 100), 100, 0));
    }

    @Test
    void fourTierFiveSourcesReachNewCombinedCapAndRespectBudgets() {
        int speed = 0;
        for (int i = 0; i < 4; i++) speed = TickWork.addSpeedPercent(speed, 32000, 128000);
        assertEquals(128000, speed);
        assertEquals(128000, TickWork.addSpeedPercent(speed, 32000, 128000));
        assertEquals(1279, TickWork.machineTickCalls(speed, 20480, 0));
        assertEquals(1279, TickWork.randomTickCalls(speed, 4096, 0.5, 20480));
        assertEquals(9, TickWork.machineTickCalls(speed, 9, 0));
    }

    @Test
    void combinedSpeedIsIndependentOfOrderAndGrouping() {
        for (int ceiling : new int[] {100, 400, 1000, 32_000}) {
            int first = TickWork.addSpeedPercent(TickWork.addSpeedPercent(200, 400, ceiling), 800, ceiling);
            int reverse = TickWork.addSpeedPercent(TickWork.addSpeedPercent(800, 400, ceiling), 200, ceiling);
            int grouped = TickWork.addSpeedPercent(200, TickWork.addSpeedPercent(400, 800, ceiling), ceiling);
            assertEquals(Math.min(1400, ceiling), first);
            assertEquals(first, reverse);
            assertEquals(first, grouped);
        }
    }

    @Test
    void machineSpeedIncludesNormalTickAndRespectsBudget() {
        assertEquals(0, TickWork.machineTickCalls(100, 100, 0));
        assertEquals(1, TickWork.machineTickCalls(200, 100, 0));
        assertEquals(7, TickWork.machineTickCalls(800, 100, 0));
        assertEquals(639, TickWork.machineTickCalls(64_000, 4096, 0));
        assertEquals(2, TickWork.machineTickCalls(800, 2, 0));
        assertEquals(0, TickWork.machineTickCalls(800, 0, 0));
    }

    @Test
    void fractionalPercentagesAreNotRoundedToWholeMultipliers() {
        assertEquals(0, TickWork.machineTickCalls(150, 100, 0));
        assertEquals(1, TickWork.machineTickCalls(150, 100, 1));
        for (int percent = 100; percent <= 128_000; percent += 137) {
            int total = 0;
            for (int tick = 0; tick < 100; tick++) {
                total += TickWork.machineTickCalls(percent, 4096, tick);
            }
            assertEquals(percent - 100, total);
        }
    }

    @Test
    void fractionalSchedulingHandlesExtremeGameTimesWithoutMultiplicationOverflow() {
        assertEquals(TickWork.machineTickCalls(175, 100, Math.floorMod(Long.MAX_VALUE, 100L)),
                TickWork.machineTickCalls(175, 100, Long.MAX_VALUE));
        assertEquals(TickWork.machineTickCalls(175, 100, Math.floorMod(Long.MIN_VALUE, 100L)),
                TickWork.machineTickCalls(175, 100, Long.MIN_VALUE));
    }

    @Test
    void disabledRandomTicksStayDisabled() {
        assertEquals(0, TickWork.randomTickCalls(6400, 0, 0, 4096));
        assertEquals(0, TickWork.randomTickCalls(100, 4096, 0, 4096));
        assertEquals(0, TickWork.randomTickCalls(6400, 4096, 0, 0));
    }

    @Test
    void randomTickRateAccountsForSectionSamplingAndFractionalSpeed() {
        assertEquals(0, TickWork.randomTickCalls(200, 3, 0.5, 100));
        assertEquals(1, TickWork.randomTickCalls(200, 3, 0.0001, 100));
        assertEquals(7, TickWork.randomTickCalls(800, 4096, 0.9, 100));
        assertEquals(2, TickWork.randomTickCalls(800, 4096, 0.9, 2));
        assertEquals(1, TickWork.randomTickCalls(150, 4096, 0.1, 100));
        assertEquals(0, TickWork.randomTickCalls(150, 4096, 0.9, 100));
    }

    @Test
    void extremeRandomTickRuleCannotOverflowTheBudget() {
        assertEquals(4096, TickWork.randomTickCalls(64_000, Integer.MAX_VALUE, 0.1, 4096));
    }

    @Test
    void scanCursorMovesAcrossAnOversizedZoneRatherThanRestarting() {
        assertEquals(8, TickWork.advanceCursor(0, 8, 27));
        assertEquals(16, TickWork.advanceCursor(8, 8, 27));
        assertEquals(5, TickWork.advanceCursor(24, 8, 27));
        assertEquals(3, TickWork.advanceCursor(30, 0, 27));
        assertEquals(0, TickWork.advanceCursor(42, 8, 0));
        assertEquals(0, TickWork.advanceCursor(0, 35_937, 33L * 33 * 33));
    }
}
