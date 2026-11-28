package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MachinePowerTest {
    @Test void approvedControllerPrices() {
        assertEquals(10_000, MachinePower.controllerCost(10_000, 0, 0, 0, false));
        assertEquals(160_000, MachinePower.controllerCost(10_000, 0, 0, 4, false));
        assertEquals(336_000, MachinePower.controllerCost(10_000, 2, 4, 4, false));
        assertEquals(672_000, MachinePower.controllerCost(10_000, 2, 4, 4, true));
        assertEquals(672_000, MachinePower.controllerCost(10_000, 2, 4, 0, true));
    }
    @Test void efficiencyIsAdditiveAndAppliedAfterEveryUpgradePenalty() {
        for (int count = 0; count <= 5; count++)
            assertEquals(10_000 - count * 500, MachinePower.efficientCost(10_000, count));
        assertEquals(252_000, MachinePower.efficientCost(MachinePower.controllerCost(10_000, 2, 4, 4, false), 5));
        assertEquals(504_000, MachinePower.efficientCost(MachinePower.controllerCost(10_000, 2, 4, 0, true), 5));
        assertEquals(7_500, MachinePower.efficientCost(10_000, Integer.MAX_VALUE));
        assertEquals(10_000, MachinePower.efficientCost(10_000, -1));
        assertEquals(0, MachinePower.efficientCost(-1, 5));
        assertEquals(1, MachinePower.efficientCost(1, 5));
        assertEquals(1_610_612_736, MachinePower.efficientCost(Integer.MAX_VALUE, 5));
    }
    @Test void malformedUpgradeCountsAndConfiguredCostsCannotOverflow() {
        assertEquals(336_000, MachinePower.controllerCost(10_000, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, false));
        assertEquals(Integer.MAX_VALUE, MachinePower.controllerCost(Integer.MAX_VALUE, 2, 4, 4, true));
        assertEquals(0, MachinePower.controllerCost(-1, 0, 0, 0, false));
        assertEquals(2, MachinePower.controllerCost(1, 1, 0, 0, false));
    }
}
