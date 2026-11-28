package dev.temporal.client;

import java.util.List;

/** Pure geometry: text lies on each outward-facing surface, never on a camera-facing billboard. */
final class FaceLabelLayout {
    static final double SURFACE_OFFSET = 0.003;
    private static final float MAX_SCALE = 0.025F;

    private FaceLabelLayout() {}

    static List<Face> faces(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
            int textWidth, int textHeight) {
        double x = (minX + maxX) / 2;
        double y = (minY + maxY) / 2;
        double z = (minZ + maxZ) / 2;
        double width = maxX - minX;
        double height = maxY - minY;
        double depth = maxZ - minZ;
        float frontScale = scale(width, height, textWidth, textHeight);
        float sideScale = scale(depth, height, textWidth, textHeight);
        float capScale = scale(width, depth, textWidth, textHeight);
        return List.of(
                new Face(x, y, maxZ + SURFACE_OFFSET, 0, 0, 1, 0, 0, frontScale),
                new Face(x, y, minZ - SURFACE_OFFSET, 0, 0, -1, 180, 0, frontScale),
                new Face(maxX + SURFACE_OFFSET, y, z, 1, 0, 0, 90, 0, sideScale),
                new Face(minX - SURFACE_OFFSET, y, z, -1, 0, 0, -90, 0, sideScale),
                new Face(x, maxY + SURFACE_OFFSET, z, 0, 1, 0, 0, -90, capScale),
                new Face(x, minY - SURFACE_OFFSET, z, 0, -1, 0, 0, 90, capScale));
    }

    private static float scale(double width, double height, int textWidth, int textHeight) {
        return (float) Math.max(0, Math.min(MAX_SCALE,
                Math.min(width * 0.8 / Math.max(1, textWidth), height * 0.6 / Math.max(1, textHeight))));
    }

    record Face(double x, double y, double z, int normalX, int normalY, int normalZ,
            float yaw, float pitch, float scale) {
        /** Coordinates are relative to the block origin; only the outward side may display text. */
        boolean visibleFrom(double cameraX, double cameraY, double cameraZ) {
            return (cameraX - x) * normalX + (cameraY - y) * normalY + (cameraZ - z) * normalZ > 0;
        }
    }
}
