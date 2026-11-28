package dev.temporal.client;

/** Small rising helix around one host, independent of a module's configured zone size. */
final class AuraLayout {
    static final int INTERVAL_TICKS = 4;
    static final int MAX_PARTICLES_PER_BURST = 48;
    static final int PARTICLES_PER_SOURCE = 3;
    static final int DISTANCE = 32;

    private AuraLayout() {}

    record Point(double x, double y, double z) {}

    static Point point(long tick, int seed, int index) {
        double phase = Math.floorMod(tick, 80L) / 80.0
                + Math.floorMod(seed, 80) / 80.0 + index / (double) PARTICLES_PER_SOURCE;
        phase -= Math.floor(phase);
        double angle = phase * Math.PI * 2;
        return new Point(0.5 + 0.65 * Math.cos(angle), 0.1 + phase,
                0.5 + 0.65 * Math.sin(angle));
    }
}
