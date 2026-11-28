package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class ProtectionSettingsTest {
    @Test void shieldAndProtectorAreNotAccelerationOrCreativeTiers() {
        for (int tier = 0; tier < ModuleSettings.VARIANT_COUNT; tier++) {
            assertEquals(tier == 6 || tier == 7, ModuleSettings.blocksAcceleration(tier));
            assertEquals(tier == 7, ModuleSettings.isProtector(tier));
            assertEquals(tier == 7 ? 1 : 0, ModuleSettings.minimumRadius(tier));
        }
        assertFalse(ModuleSettings.isCreative(6));
        assertFalse(ModuleSettings.isCreative(7));
    }

    @Test void hostShieldCoversExactlyItsHost() {
        var area = new ModuleSettings(6, 0, 0, 0).area();
        assertEquals(1, area.volume());
        assertEquals(new ModuleArea.Offset(0, 0, 0), area.offset(0));
    }

    @Test void protectorMinimumAndMaximumIncludeCenterAndAllFaces() {
        for (int horizontal : new int[] {1, 2, 8, 16}) {
            for (int vertical : new int[] {1, 2, 8, 16}) {
                var area = new ModuleSettings(7, horizontal, vertical, 0).area();
                var offsets = new HashSet<ModuleArea.Offset>();
                for (int i = 0; i < area.volume(); i++) {
                    var p = area.offset(i);
                    assertTrue(Math.abs(p.x()) <= horizontal && Math.abs(p.z()) <= horizontal);
                    assertTrue(Math.abs(p.y()) <= vertical);
                    assertTrue(offsets.add(p));
                }
                assertEquals((2 * horizontal + 1) * (2 * horizontal + 1) * (2 * vertical + 1), offsets.size());
                assertTrue(offsets.contains(new ModuleArea.Offset(-horizontal, -vertical, -horizontal)));
                assertTrue(offsets.contains(new ModuleArea.Offset(horizontal, vertical, horizontal)));
                assertTrue(offsets.contains(new ModuleArea.Offset(0, 0, 0)));
                assertTrue(offsets.size() >= 27 && offsets.size() <= 35937);
            }
        }
    }
}
