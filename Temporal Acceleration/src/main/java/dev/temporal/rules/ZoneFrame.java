package dev.temporal.rules;

import java.util.ArrayList;
import java.util.List;

/** Three short world-space arms per corner, leaving the middle of every edge unobstructed. */
public final class ZoneFrame {
    public static final double THICKNESS = 3.0 / 64.0;
    public static final double ARM_LENGTH = 3.0 / 16.0;
    public record Beam(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {}

    public static List<Beam> corners(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!Double.isFinite(minX) || !Double.isFinite(minY) || !Double.isFinite(minZ)
                || !Double.isFinite(maxX) || !Double.isFinite(maxY) || !Double.isFinite(maxZ)
                || minX >= maxX || minY >= maxY || minZ >= maxZ) return List.of();
        double[][] coordinates = {{minX, maxX}, {minY, maxY}, {minZ, maxZ}};
        double half = THICKNESS / 2;
        List<Beam> beams = new ArrayList<>(24);
        for (int axis = 0; axis < 3; axis++) {
            double length = Math.min(ARM_LENGTH, (coordinates[axis][1] - coordinates[axis][0]) / 3);
            for (int side = 0; side < 2; side++)
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                double[] lo = new double[3], hi = new double[3];
                lo[axis] = side == 0 ? coordinates[axis][0] - half : coordinates[axis][1] - length;
                hi[axis] = side == 0 ? coordinates[axis][0] + length : coordinates[axis][1] + half;
                int u = (axis + 1) % 3, v = (axis + 2) % 3;
                lo[u] = coordinates[u][a] - half; hi[u] = coordinates[u][a] + half;
                lo[v] = coordinates[v][b] - half; hi[v] = coordinates[v][b] + half;
                beams.add(new Beam(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]));
            }
        }
        return List.copyOf(beams);
    }
    private ZoneFrame() {}
}
