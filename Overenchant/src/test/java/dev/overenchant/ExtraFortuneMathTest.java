package dev.overenchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.overenchant.enchant.ExtraFortuneMath;
import org.junit.jupiter.api.Test;

class ExtraFortuneMathTest {
    @Test
    void dropMultiplierGoesFrom1_5To4() {
        double[] expected = {1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0};
        for (int level = 0; level <= 6; level++) {
            assertEquals(expected[level], ExtraFortuneMath.dropMultiplier(level), 1e-9, "level " + level);
        }
    }

    @Test
    void wearMultiplierIsCappedAt3() {
        double[] expected = {1.0, 1.5, 2.0, 2.5, 3.0, 3.0, 3.0};
        for (int level = 0; level <= 6; level++) {
            assertEquals(expected[level], ExtraFortuneMath.wearMultiplier(level), 1e-9, "level " + level);
        }
    }

    @Test
    void randomRoundRoundsUpWithProbabilityOfTheFraction() {
        assertEquals(2, ExtraFortuneMath.randomRound(1.5, 0.49f));
        assertEquals(1, ExtraFortuneMath.randomRound(1.5, 0.5f));
        assertEquals(3, ExtraFortuneMath.randomRound(3.0, 0.0f));
        assertEquals(3, ExtraFortuneMath.randomRound(3.0, 0.99f));
    }

    @Test
    void randomRoundKeepsTheAverage() {
        int samples = 10_000;
        long total = 0;
        for (int i = 0; i < samples; i++) {
            total += ExtraFortuneMath.randomRound(2.5, (i + 0.5f) / samples);
        }
        assertEquals(2.5, (double) total / samples, 1e-3);
    }
}
