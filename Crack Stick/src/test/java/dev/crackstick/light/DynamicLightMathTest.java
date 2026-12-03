package dev.crackstick.light;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crackstick.CrackStick;
import org.junit.jupiter.api.Test;

class DynamicLightMathTest {
    @Test
    void fullLevelAtTheSource() {
        assertEquals(CrackStick.LIGHT_LEVEL, DynamicLightMath.levelAt(0, 0, 0));
    }

    @Test
    void weakerThanATorch() {
        assertTrue(CrackStick.LIGHT_LEVEL < 14);
    }

    @Test
    void stillLitFiveBlocksAway() {
        assertEquals(CrackStick.LIGHT_LEVEL - 5, DynamicLightMath.levelAt(5, 0, 0));
        assertTrue(DynamicLightMath.levelAt(5, 5, 0) > 0);
    }

    @Test
    void darkBeyondTheReach() {
        assertEquals(0, DynamicLightMath.levelAt(CrackStick.LIGHT_LEVEL, 0, 0));
        assertEquals(0, DynamicLightMath.levelAt(-20, 4, 0));
    }

    @Test
    void decreasesWithDistance() {
        for (int d = 1; d < CrackStick.LIGHT_LEVEL; d++)
            assertTrue(DynamicLightMath.levelAt(d, 0, 0) < DynamicLightMath.levelAt(d - 1, 0, 0));
    }
}
