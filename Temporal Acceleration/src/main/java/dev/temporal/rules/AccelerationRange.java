package dev.temporal.rules;

/** Pure rules for one target. No shared or global target state is stored here. */
public record AccelerationRange(int minimum, int maximum) {
    public AccelerationRange {
        if (!isAllowedMultiplier(minimum) || !isAllowedMultiplier(maximum)) {
            throw new IllegalArgumentException("Acceleration bounds must be powers of two between 2 and 1024");
        }
        // A reversed TOML pair still produces a safe, usable range.
        maximum = Math.max(minimum, maximum);
    }

    public static boolean isAllowedMultiplier(int value) {
        return value >= 2 && value <= AccelerationLimits.MAX_RESERVOIR_MULTIPLIER
                && (value & (value - 1)) == 0;
    }

    /** 1 (or less) means inactive. Each use doubles speed, saturating at the ceiling. */
    public int nextMultiplier(int current) {
        if (current <= 1) {
            return minimum;
        }
        // Normalize stale target values after configuration changes before advancing.
        int normalized = Integer.highestOneBit(Math.clamp(current, minimum, maximum));
        return (int) Math.min((long) normalized * 2L, maximum);
    }
}
