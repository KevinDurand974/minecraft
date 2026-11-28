package dev.temporal.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ModuleModelLayoutTest {
    @Test void cubeModelIsCenteredAndItsBackTouchesTheSurface() {
        var p = ModuleModelLayout.fit(1, 1, .125, .125, .4375, .875, .875, .6375);
        assertEquals(.375F, p.scale());
        assertEquals(-.5, p.x());
        assertEquals(-.5, p.y());
        assertEquals(0, .4375 + p.z());
        assertTrue(.75 * p.scale() <= .6);
    }

    @Test void thinFacesFitWithoutChangingModelProportions() {
        var p = ModuleModelLayout.fit(1, .125, -.375, -.375, -.0625, .375, .375, .1375);
        assertEquals(.075F, p.scale(), .00001);
        assertEquals(0, p.x(), 1.0e-12);
        assertEquals(0, p.y(), 1.0e-12);
        assertEquals(.0625, p.z());
        assertTrue(.75 * p.scale() <= .125);
    }

    @Test void itemModelCenteringDoesNotChangeItsPhysicalPlacement() {
        var positive = ModuleModelLayout.fit(1, 1, .125, .125, .4375, .875, .875, .6375);
        var centered = ModuleModelLayout.fit(1, 1, -.375, -.375, -.0625, .375, .375, .1375);
        assertEquals(positive.scale(), centered.scale());
        assertEquals(.125 + positive.x(), -.375 + centered.x());
        assertEquals(.4375 + positive.z(), -.0625 + centered.z());
    }

    @Test void approvedHourglassOccupiesFourAndAHalfPixelsAndAtMostOnePixelInDepthOnAFullFace() {
        var p = ModuleModelLayout.fit(1, 1, 2.0 / 16, 2.0 / 16, 7.5 / 16,
                14.0 / 16, 14.0 / 16, 8.5 / 16);
        assertEquals(4.5 / 16, 12.0 / 16 * p.scale(), 1.0e-9);
        assertTrue(1.0 / 16 * p.scale() <= 1.0 / 16);
    }

    @Test void degenerateFacesAndModelsAreNotRendered() {
        assertEquals(0, ModuleModelLayout.fit(0, 1, 0, 0, 0, 1, 1, 1).scale());
        assertEquals(0, ModuleModelLayout.fit(1, 0, 0, 0, 0, 1, 1, 1).scale());
        assertEquals(0, ModuleModelLayout.fit(1, 1, 0, 0, 0, 0, 1, 1).scale());
        assertEquals(0, ModuleModelLayout.fit(1, 1, 0, 0, 0, 1, 1, 0).scale());
        assertEquals(0, ModuleModelLayout.fit(Double.NaN, 1, 0, 0, 0, 1, 1, 1).scale());
    }
}
