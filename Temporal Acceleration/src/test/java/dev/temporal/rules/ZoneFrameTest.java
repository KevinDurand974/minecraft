package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ZoneFrameTest {
    private static final double EPS = 1e-9;
    @Test void twentyFourShortArmsCoverEightCornersInsteadOfWholeEdges() {
        var arms = ZoneFrame.corners(0, 0, 0, 3, 2, 1);
        assertEquals(24, arms.size());
        assertEquals(24, arms.stream().distinct().count());
        int[] counts = new int[3];
        for (var beam : arms) {
            double[] size = {beam.maxX() - beam.minX(), beam.maxY() - beam.minY(), beam.maxZ() - beam.minZ()};
            int longAxes = 0;
            for (int axis = 0; axis < 3; axis++) {
                if (size[axis] > ZoneFrame.THICKNESS + EPS) {
                    counts[axis]++; longAxes++;
                    assertEquals(ZoneFrame.ARM_LENGTH + ZoneFrame.THICKNESS / 2, size[axis], EPS);
                } else assertEquals(ZoneFrame.THICKNESS, size[axis], EPS);
            }
            assertEquals(1, longAxes);
            assertFalse(contains(beam, 1.5, 0, 0), "Middle of X edge must stay thin");
            assertFalse(contains(beam, 0, 1, 0), "Middle of Y edge must stay thin");
            assertFalse(contains(beam, 0, 0, .5), "Middle of Z edge must stay thin");
        }
        assertArrayEquals(new int[] {8, 8, 8}, counts);
        for (double x : new double[] {0, 3}) for (double y : new double[] {0, 2}) for (double z : new double[] {0, 1})
            assertEquals(3, arms.stream().filter(b -> contains(b, x, y, z)).count());
    }
    @Test void negativeCoordinatesAndShortBoundsKeepAnOpenMiddle() {
        double half = ZoneFrame.THICKNESS / 2;
        var arms = ZoneFrame.corners(-12, -4, 8, -11, -3, 26);
        assertEquals(24, arms.size());
        assertTrue(arms.stream().allMatch(b -> b.minX() >= -12 - half && b.maxX() <= -11 + half
                && b.minY() >= -4 - half && b.maxY() <= -3 + half
                && b.minZ() >= 8 - half && b.maxZ() <= 26 + half));
        var small = ZoneFrame.corners(0, 0, 0, .3, .3, .3);
        assertTrue(small.stream().noneMatch(b -> contains(b, .15, 0, 0)));
    }
    @Test void degenerateAndNonFiniteBoundsDoNotGenerateGeometry() {
        assertTrue(ZoneFrame.corners(0, 0, 0, 0, 1, 1).isEmpty());
        assertTrue(ZoneFrame.corners(2, 0, 0, 1, 1, 1).isEmpty());
        assertTrue(ZoneFrame.corners(Double.NaN, 0, 0, 1, 1, 1).isEmpty());
        assertTrue(ZoneFrame.corners(0, 0, 0, 1, Double.POSITIVE_INFINITY, 1).isEmpty());
    }
    private static boolean contains(ZoneFrame.Beam b, double x, double y, double z) {
        return x >= b.minX() && x <= b.maxX() && y >= b.minY() && y <= b.maxY() && z >= b.minZ() && z <= b.maxZ();
    }
}
