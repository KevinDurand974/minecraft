package dev.crackstick.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThrowPowerTest {
    @Test
    void aTapThrowsNothing() {
        assertEquals(0F, ThrowPower.velocity(0));
        assertEquals(0F, ThrowPower.velocity(ThrowPower.MIN_CHARGE_TICKS - 1));
    }

    @Test
    void chargingThrowsHarderUpToFullCharge() {
        float previous = 0F;
        for (int ticks = ThrowPower.MIN_CHARGE_TICKS; ticks <= ThrowPower.FULL_CHARGE_TICKS; ticks++) {
            float velocity = ThrowPower.velocity(ticks);
            assertTrue(velocity > previous, "velocity must grow at " + ticks + " ticks");
            previous = velocity;
        }
        assertEquals(ThrowPower.MAX_VELOCITY, ThrowPower.velocity(ThrowPower.FULL_CHARGE_TICKS), 1e-6);
        assertEquals(ThrowPower.MAX_VELOCITY, ThrowPower.velocity(200), 1e-6);
    }
}
