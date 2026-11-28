package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class ModuleAreaTest {
    @Test void flatHorizontalAreaAndVerticalColumnAreIndependent() {
        assertEquals(25, new ModuleArea(2, 0).volume());
        assertEquals(7, new ModuleArea(0, 3).volume());
        assertEquals(75, new ModuleArea(2, 1).volume());
        assertEquals(35937, new ModuleArea(16, 16).volume());
    }

    @Test void everyAsymmetricPositionIsUniqueCenteredAndInsideBounds() {
        for (var area : new ModuleArea[] {new ModuleArea(0, 0), new ModuleArea(0, 16),
                new ModuleArea(16, 0), new ModuleArea(2, 5), new ModuleArea(16, 16)}) {
            var seen = new HashSet<ModuleArea.Offset>();
            for (int i = 0; i < area.volume(); i++) {
                var offset = area.offset(i);
                assertTrue(Math.abs(offset.x()) <= area.horizontalRadius());
                assertTrue(Math.abs(offset.y()) <= area.verticalRadius());
                assertTrue(Math.abs(offset.z()) <= area.horizontalRadius());
                assertTrue(seen.add(offset));
            }
            assertEquals(area.volume(), seen.size());
            assertTrue(seen.contains(new ModuleArea.Offset(0, 0, 0)));
            assertTrue(seen.contains(new ModuleArea.Offset(-area.horizontalRadius(), -area.verticalRadius(), -area.horizontalRadius())));
            assertTrue(seen.contains(new ModuleArea.Offset(area.horizontalRadius(), area.verticalRadius(), area.horizontalRadius())));
            assertThrows(IndexOutOfBoundsException.class, () -> area.offset(-1));
            assertThrows(IndexOutOfBoundsException.class, () -> area.offset(area.volume()));
        }
    }

    @Test void invalidVerticalOrHorizontalRadiiAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ModuleArea(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ModuleArea(17, 0));
        assertThrows(IllegalArgumentException.class, () -> new ModuleArea(0, -1));
        assertThrows(IllegalArgumentException.class, () -> new ModuleArea(0, 17));
    }

    @Test void settingsClampEachAxisToItsOwnCeiling() {
        var settings = new ModuleSettings(4, 12, 3, 32000);
        assertEquals(new ModuleSettings(4, 2, 3, 400), settings.limitedTo(2, 8, 400));
        assertEquals(new ModuleSettings(4, 12, 0, 32000), settings.limitedTo(16, 0, 128000));
        assertEquals(25 * 7 * 25, settings.volume());
        assertEquals(new ModuleSettings(4, 6, 6, 400), new ModuleSettings(4, 6, 400));
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(0, 0, 17, 100));
    }
}
