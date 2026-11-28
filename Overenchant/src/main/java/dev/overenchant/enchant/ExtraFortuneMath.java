package dev.overenchant.enchant;

/** Pure numbers behind Extra Fortune, kept free of Minecraft types so they can be unit-tested. */
public final class ExtraFortuneMath {
    /** Durability wear never exceeds this multiplier, whatever the level. */
    public static final double MAX_WEAR_MULTIPLIER = 3.0;

    private ExtraFortuneMath() {
    }

    /** Fortune drop multiplier: I = x1.5, +0.5 per level, VI = x4. Level 0 = no effect. */
    public static double dropMultiplier(int level) {
        return level <= 0 ? 1.0 : 1.0 + 0.5 * level;
    }

    /** Durability wear multiplier: I = x1.5, +0.5 per level, capped at x3 (level IV and above). */
    public static double wearMultiplier(int level) {
        return level <= 0 ? 1.0 : Math.min(1.0 + 0.5 * level, MAX_WEAR_MULTIPLIER);
    }

    /**
     * Rounds {@code value} to an integer, rounding up with probability equal to its fractional part,
     * so the average stays exact (x1.5 on 1 gives 1 or 2, averaging 1.5).
     *
     * @param roll uniform random number in [0, 1)
     */
    public static int randomRound(double value, float roll) {
        int whole = (int) Math.floor(value);
        return roll < value - whole ? whole + 1 : whole;
    }
}
