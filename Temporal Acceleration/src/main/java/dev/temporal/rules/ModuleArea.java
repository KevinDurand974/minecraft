package dev.temporal.rules;

/** Centered cuboid: X/Z share the horizontal radius; Y has its own vertical radius. */
public record ModuleArea(int horizontalRadius, int verticalRadius) {
    public ModuleArea {
        if (horizontalRadius < 0 || horizontalRadius > AccelerationLimits.MAX_BLOCK_RADIUS
                || verticalRadius < 0 || verticalRadius > AccelerationLimits.MAX_BLOCK_RADIUS)
            throw new IllegalArgumentException("Invalid module area");
    }

    public int width() { return 2 * horizontalRadius + 1; }
    public int height() { return 2 * verticalRadius + 1; }
    public int volume() { return width() * height() * width(); }

    public record Offset(int x, int y, int z) {}

    public Offset offset(long index) {
        if (index < 0 || index >= volume()) throw new IndexOutOfBoundsException("Invalid module position");
        return new Offset((int) (index % width()) - horizontalRadius,
                (int) ((index / width()) % height()) - verticalRadius,
                (int) (index / ((long) width() * height())) - horizontalRadius);
    }
}
