package dev.temporal.rules;

/** Bounded tick math shared by the engine and unit tests. Speeds are total percentages: 100 = normal. */
public final class TickWork {
    private TickWork() {}

    /** Zero is the initial accumulator; subtract the normal 100% only after all sources are added. */
    public static int addSpeedPercent(int current, int source, int ceiling) {
        return (int) Math.min((long) current + source,
                Math.min(ceiling, AccelerationLimits.MAX_BLOCK_SPEED_PERCENT));
    }

    /** Expected extra random ticks, sampled without iterating randomTickSpeed times.
     * Vanilla samples positions in 4096-block sections. This preserves the mean, not its exact distribution.
     */
    public static int randomTickCalls(int speedPercent, int randomTickSpeed, double sample, int budget) {
        if (speedPercent <= 100 || randomTickSpeed <= 0 || budget <= 0) {
            return 0;
        }
        double expected = (speedPercent - 100L) * (double) randomTickSpeed / (100.0 * 4096.0);
        double whole = Math.floor(expected);
        double sampled = whole + (sample < expected - whole ? 1 : 0);
        return (int) Math.min(sampled, budget);
    }

    /** Deterministic fractional scheduling over 100 game ticks, without per-target residual state.
     * For example, 150% adds one tick every other game tick. Budgets may discard extra work, never defer it.
     */
    public static int machineTickCalls(int speedPercent, int budget, long gameTick) {
        if (speedPercent <= 100 || budget <= 0) {
            return 0;
        }
        int extraPercent = speedPercent - 100;
        int whole = extraPercent / 100;
        int remainder = extraPercent % 100;
        int phase = (int) Math.floorMod(gameTick, 100L);
        int fractional = (phase + 1) * remainder / 100 - phase * remainder / 100;
        return Math.min(whole + fractional, budget);
    }

    public static long advanceCursor(long cursor, int scanned, long volume) {
        if (volume <= 0) {
            return 0;
        }
        return (cursor % volume + scanned) % volume;
    }
}
