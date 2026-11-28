package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ControllerRulesTest {
    @Test void speedBoostersWalkTheFiveModuleTiersAndCreativeOverridesThem() {
        for (int i = 0; i <= 4; i++) assertEquals(i, ControllerRules.speedTier(i, false));
        assertEquals(0, ControllerRules.speedTier(Integer.MIN_VALUE, false));
        assertEquals(4, ControllerRules.speedTier(Integer.MAX_VALUE, false));
        assertEquals(ModuleSettings.CREATIVE_TIER, ControllerRules.speedTier(0, true));
        assertEquals(ModuleSettings.CREATIVE_TIER, ControllerRules.speedTier(4, true));
    }

    @Test void baseCubeIncludesSixteenButNotSeventeen() {
        assertTrue(ControllerRules.inRange(0, 0, 0, 16, 16, 16));
        assertTrue(ControllerRules.inRange(0, 0, 0, -16, -16, -16));
        assertFalse(ControllerRules.inRange(0, 0, 0, 17, 0, 0));
        assertFalse(ControllerRules.inRange(0, 0, 0, 0, -17, 0));
        assertFalse(ControllerRules.inRange(0, 0, 0, 0, 0, 17));
    }
    @Test void upgradesIncreaseCapacityAndRadiusWithHardCaps() {
        assertEquals(9, ControllerRules.slots(0));
        assertEquals(18, ControllerRules.slots(1));
        assertEquals(27, ControllerRules.slots(2));
        assertEquals(27, ControllerRules.slots(99));
        assertEquals(9, ControllerRules.slots(-1));
        for (int i = 0; i <= 4; i++) assertEquals(16 + 8 * i, ControllerRules.radius(i));
        assertEquals(48, ControllerRules.radius(99));
        assertEquals(16, ControllerRules.radius(-1));
        assertTrue(ControllerRules.inRange(0, 0, 0, 48, -48, 48, 48));
        assertFalse(ControllerRules.inRange(0, 0, 0, 49, 0, 0, 48));
    }
    @Test void rangeIsCenteredOnMachineAndCoordinateSubtractionDoesNotOverflow() {
        assertTrue(ControllerRules.inRange(-100, 70, 500, -84, 54, 484));
        assertFalse(ControllerRules.inRange(Integer.MIN_VALUE, 0, 0, Integer.MAX_VALUE, 0, 0));
    }
    @Test void twentySevenPotentialSlotsAndSpeedsWithinConfiguredCeilingAreAllowed() {
        for (int i = 0; i < 27; i++) assertTrue(ControllerRules.validSlot(i));
        assertFalse(ControllerRules.validSlot(-1));
        assertFalse(ControllerRules.validSlot(27));
        assertEquals(100, ControllerRules.speed(ControllerRules.INITIAL_SPEED, 32000));
        assertEquals(32000, ControllerRules.speed(128000, 32000));
        assertEquals(100, ControllerRules.speed(-1, 32000));
        assertEquals(100, ControllerRules.speed(100, 40));
        for (int legacy : new int[] {0, 40, 99}) assertEquals(100, ControllerRules.speed(legacy, 32000));
        assertEquals(150, ControllerRules.speed(150, 32000));
    }
}
