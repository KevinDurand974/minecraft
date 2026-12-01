package dev.friendlylibrary.rules;

import static dev.friendlylibrary.rules.EnchantPoints.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EnchantPointsTest {
    @Test void pointsDoubleEachLevel() { assertEquals(1, points(1)); assertEquals(2, points(2)); assertEquals(4, points(3)); assertEquals(16, points(5)); assertEquals(1L << 62, points(63)); }
    @Test void pointsRejectsAboveCap() { assertThrows(IllegalArgumentException.class, () -> points(64)); }
    @Test void saturates() { assertEquals(Long.MAX_VALUE, addSaturating(Long.MAX_VALUE - 1, 5)); }
    @Test void affordable() { assertEquals(4, maxAffordableLevel(15, 5)); assertEquals(5, maxAffordableLevel(16, 5)); assertEquals(5, maxAffordableLevel(37, 5)); assertEquals(1, maxAffordableLevel(3, 1)); assertEquals(0, maxAffordableLevel(0, 5)); assertEquals(8, maxAffordableLevel(512, 8)); assertEquals(63, maxAffordableLevel(Long.MAX_VALUE, 255)); }
    @Test void repairCostMatchesSpecExamples() { assertEquals(0, repairCost(1)); assertEquals(3, repairCost(4)); assertEquals(15, repairCost(16)); assertEquals(31, repairCost(21)); assertEquals(1, repairCost(2)); assertEquals(7, repairCost(5)); }
}
