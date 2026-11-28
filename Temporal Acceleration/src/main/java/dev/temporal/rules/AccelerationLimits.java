package dev.temporal.rules;

/** Absolute limits and initial server defaults; time is measured in game ticks, never wall-clock time. */
public final class AccelerationLimits {
    public static final int NORMAL_SPEED_PERCENT = 100;
    public static final int MAX_BLOCK_SPEED_PERCENT = 128_000;
    public static final int DEFAULT_MAX_BLOCK_SPEED_PERCENT = 128_000;
    public static final int MAX_BLOCK_RADIUS = 16;
    public static final int MAX_RESERVOIR_MULTIPLIER = 1_024;
    public static final int MAX_RESERVOIR_TICKS = Integer.MAX_VALUE;
    // A configurable capacity of 30 days, at 20 game ticks per second.
    public static final int DEFAULT_RESERVOIR_CAPACITY_TICKS = 30 * 24 * 60 * 60 * 20;

    private AccelerationLimits() {}
}
