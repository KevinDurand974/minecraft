package dev.temporal.rules;

/** Prepaid effect measured in simulated ticks, independent of the number of machine calls. */
public record TimedAcceleration(int multiplier, long startedAt, int durationTicks) {
    public static final int DEFAULT_DURATION_TICKS = 30 * 20;

    public TimedAcceleration {
        if (multiplier < 2 || multiplier > 1024 || durationTicks < 1 || durationTicks > 72_000) {
            throw new IllegalArgumentException("Invalid multiplier or duration");
        }
    }

    public int remainingTicks(long now) {
        long elapsed = Math.max(0, now - startedAt);
        return (int) Math.max(0, durationTicks - elapsed);
    }

    public int refundableTicks(long now) {
        return remainingTicks(now) * multiplier;
    }

    public int cost() {
        return durationTicks * multiplier;
    }
}
