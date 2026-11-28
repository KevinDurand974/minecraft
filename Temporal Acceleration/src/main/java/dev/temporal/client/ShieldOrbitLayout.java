package dev.temporal.client;

/** Continuous, tick-interpolated positions shared by both shields; coordinates relative to the block. */
final class ShieldOrbitLayout {
    static final float SCALE = .8f;
    private static final int PERIOD_TICKS = 160;
    record Pose(double x, double y, double z, float yaw) {}

    static Pose at(long tick, float partialTick, int shield) {
        if (shield < 0 || shield > 1) throw new IllegalArgumentException("Expected shield 0 or 1");
        double phase = Math.floorMod(tick, PERIOD_TICKS) + Math.clamp(partialTick, 0, 1);
        double degrees = phase * 360 / PERIOD_TICKS + shield * 180;
        double angle = Math.toRadians(degrees);
        return new Pose(.5 + 4.3 / 16 * Math.sin(angle), 9.0 / 16,
                .5 + 4.3 / 16 * Math.cos(angle), (float) degrees);
    }

    private ShieldOrbitLayout() {}
}
