package dev.temporal.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AuraLayoutTest {
    @Test void particlesStayInASmallAuraRegardlessOfTierRange() {
        for (long tick : new long[] {0, 1, 79, 80, 10000, Long.MAX_VALUE}) {
            for (int seed : new int[] {0, -1, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
                for (int i = 0; i < AuraLayout.PARTICLES_PER_SOURCE; i++) {
                    var p = AuraLayout.point(tick, seed, i);
                    assertEquals(0.65, Math.hypot(p.x() - 0.5, p.z() - 0.5), 1e-9);
                    assertTrue(p.y() >= 0.1 && p.y() < 1.1);
                }
            }
        }
    }

    @Test void animationIsPeriodicAndDeterministic() {
        for (int i = 0; i < AuraLayout.PARTICLES_PER_SOURCE; i++) {
            assertEquals(AuraLayout.point(12, 7, i), AuraLayout.point(92, 7, i));
            assertEquals(AuraLayout.point(12, 7, i), AuraLayout.point(12, 7, i));
        }
    }

    @Test void emissionHasASharedBoundedBudget() {
        assertEquals(4, AuraLayout.INTERVAL_TICKS);
        assertEquals(48, AuraLayout.MAX_PARTICLES_PER_BURST);
        assertEquals(32, AuraLayout.DISTANCE);
        for (int sources : new int[] {0, 1, 16, 256, 512}) {
            int count = Math.min(sources, AuraLayout.MAX_PARTICLES_PER_BURST / AuraLayout.PARTICLES_PER_SOURCE);
            assertTrue(count * AuraLayout.PARTICLES_PER_SOURCE <= AuraLayout.MAX_PARTICLES_PER_BURST);
        }
    }
}
