package dev.temporal.client;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ShieldOrbitLayoutTest {
    @Test void shieldsAreOppositeAtFixedHeightAndConstantRadius() {
        for (long tick : new long[] {0, 1, 39, 80, 159, Long.MAX_VALUE}) {
            var a = ShieldOrbitLayout.at(tick, .5f, 0);
            var b = ShieldOrbitLayout.at(tick, .5f, 1);
            assertEquals(1, a.x() + b.x(), 1e-9);
            assertEquals(1, a.z() + b.z(), 1e-9);
            assertEquals(9.0 / 16, a.y(), 1e-9);
            assertEquals(4.3 / 16, Math.hypot(a.x() - .5, a.z() - .5), 1e-9);
        }
    }

    @Test void framesInterpolateAndLoopSeamlessly() {
        var start = ShieldOrbitLayout.at(0, 0, 0);
        var half = ShieldOrbitLayout.at(0, .5f, 0);
        assertTrue(half.x() > start.x());
        assertEquals(1.125, half.yaw(), 1e-6);
        var end = ShieldOrbitLayout.at(159, 1, 0);
        assertEquals(start.x(), end.x(), 1e-9);
        assertEquals(start.z(), end.z(), 1e-9);
        assertEquals(start, ShieldOrbitLayout.at(160, 0, 0));
    }

    @Test void invalidShieldIsRejectedAndPartialTickIsClamped() {
        assertThrows(IllegalArgumentException.class, () -> ShieldOrbitLayout.at(0, 0, 2));
        assertEquals(ShieldOrbitLayout.at(0, 0, 0), ShieldOrbitLayout.at(0, -1, 0));
        assertEquals(ShieldOrbitLayout.at(0, 1, 0), ShieldOrbitLayout.at(0, 2, 0));
    }
}
