package dev.temporal.client;

/** Places the actual baked model against a host face, independent of item-model centering conventions. */
final class ModuleModelLayout {
    record Placement(float scale, double x, double y, double z) {}

    static Placement fit(double faceWidth, double faceHeight,
            double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double width = maxX - minX;
        double height = maxY - minY;
        if (!(faceWidth > 0 && faceHeight > 0 && width > 0 && height > 0 && maxZ > minZ)
                || !Double.isFinite(faceWidth + faceHeight + minX + minY + minZ + maxX + maxY + maxZ))
            return new Placement(0, 0, 0, 0);
        float scale = (float) (.75 * Math.min(.5, Math.min(faceWidth * .6 / width, faceHeight * .6 / height)));
        return new Placement(scale, -(minX + maxX) / 2, -(minY + maxY) / 2, -minZ);
    }

    private ModuleModelLayout() {}
}
