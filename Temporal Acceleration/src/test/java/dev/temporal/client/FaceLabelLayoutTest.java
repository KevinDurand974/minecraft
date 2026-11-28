package dev.temporal.client;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FaceLabelLayoutTest {
    private static List<FaceLabelLayout.Face> cube() {
        return FaceLabelLayout.faces(0, 0, 0, 1, 1, 1, 30, 9);
    }

    @Test void sixDistinctOutwardFaces() {
        var faces = cube();
        assertEquals(6, faces.size());
        assertEquals(6, faces.stream().map(f -> List.of(f.normalX(), f.normalY(), f.normalZ())).distinct().count());
        for (var f : faces) {
            assertEquals(1, Math.abs(f.normalX()) + Math.abs(f.normalY()) + Math.abs(f.normalZ()));
        }
    }

    @Test void frontAndBackAreAttachedToTheirOwnSurfaces() {
        var south = cube().get(0);
        var north = cube().get(1);
        assertEquals(0.5, south.x());
        assertEquals(0.5, south.y());
        assertEquals(1 + FaceLabelLayout.SURFACE_OFFSET, south.z());
        assertEquals(-FaceLabelLayout.SURFACE_OFFSET, north.z());
    }

    @Test void sideLabelsStayAtMidHeightEvenWhenAnotherBlockIsAbove() {
        for (var face : cube().subList(0, 4)) {
            assertEquals(0.5, face.y());
        }
        assertEquals(1 + FaceLabelLayout.SURFACE_OFFSET, cube().get(4).y());
        assertEquals(-FaceLabelLayout.SURFACE_OFFSET, cube().get(5).y());
    }

    @Test void rotationsPointTheTextNormalOutwardsIncludingTopAndBottom() {
        for (var face : cube()) {
            double yaw = Math.toRadians(face.yaw());
            double pitch = Math.toRadians(face.pitch());
            assertEquals(face.normalX(), Math.sin(yaw) * Math.cos(pitch), 1e-6);
            assertEquals(face.normalY(), -Math.sin(pitch), 1e-6);
            assertEquals(face.normalZ(), Math.cos(yaw) * Math.cos(pitch), 1e-6);
        }
    }

    @Test void oppositeFacesDoNotShowMirroredTextThroughTheBlock() {
        var faces = cube();
        assertTrue(faces.get(0).visibleFrom(0.5, 0.5, 3));
        assertFalse(faces.get(1).visibleFrom(0.5, 0.5, 3));
        assertTrue(faces.get(1).visibleFrom(0.5, 0.5, -2));
        assertFalse(faces.get(0).visibleFrom(0.5, 0.5, -2));
        assertEquals(3, faces.stream().filter(f -> f.visibleFrom(3, 3, 3)).count());
    }

    @Test void partialBlockBoundsAreUsedInsteadOfAFloatingUnitCube() {
        var faces = FaceLabelLayout.faces(0.0625, 0, 0.0625, 0.9375, 0.875, 0.9375, 30, 9);
        assertEquals(0.4375, faces.get(0).y());
        assertEquals(0.9375 + FaceLabelLayout.SURFACE_OFFSET, faces.get(0).z());
        assertEquals(0.875 + FaceLabelLayout.SURFACE_OFFSET, faces.get(4).y());
    }

    @Test void textFitsEachSurfaceWithoutEnlargingForLongLabels() {
        for (var face : FaceLabelLayout.faces(0, 0, 0, 1, 0.125, 1, 60, 9)) {
            assertTrue(face.scale() > 0);
            assertTrue(face.scale() <= 0.025F);
            assertTrue(face.scale() * 60 <= 0.8 + 1e-6);
            if (face.normalY() == 0) assertTrue(face.scale() * 9 <= 0.125 * 0.6 + 1e-6);
        }
    }

    @Test void zeroHeightSurfacesAreNotScaledIntoInvalidGeometry() {
        var faces = FaceLabelLayout.faces(0, 0, 0, 1, 0, 1, 0, 0);
        for (var face : faces.subList(0, 4)) assertEquals(0, face.scale());
    }
}
