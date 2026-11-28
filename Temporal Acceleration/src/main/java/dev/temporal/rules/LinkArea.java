package dev.temporal.rules;

/** Inclusive A/B selection; bounded before any enumeration or chunk access. */
public record LinkArea(int ax, int ay, int az, int bx, int by, int bz) {
    public static final int MAX_VOLUME = 18;
    public long volume() {
        try {
            return Math.multiplyExact(Math.multiplyExact(Math.abs((long) bx - ax) + 1,
                    Math.abs((long) by - ay) + 1), Math.abs((long) bz - az) + 1);
        } catch (ArithmeticException overflow) { return Long.MAX_VALUE; }
    }
    public boolean valid() { return volume() <= MAX_VOLUME; }
    public int minX() { return Math.min(ax, bx); }
    public int minY() { return Math.min(ay, by); }
    public int minZ() { return Math.min(az, bz); }
    public int maxX() { return Math.max(ax, bx); }
    public int maxY() { return Math.max(ay, by); }
    public int maxZ() { return Math.max(az, bz); }
    public boolean inRange(int x, int y, int z) {
        return inRange(x, y, z, ControllerRules.RADIUS);
    }
    public boolean inRange(int x, int y, int z, int radius) {
        return valid() && ControllerRules.inRange(x, y, z, minX(), minY(), minZ(), radius)
                && ControllerRules.inRange(x, y, z, maxX(), maxY(), maxZ(), radius);
    }
}
