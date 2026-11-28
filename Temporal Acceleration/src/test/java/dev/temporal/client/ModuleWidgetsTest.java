package dev.temporal.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ModuleWidgetsTest {
    @Test void keyboardAdvancesEveryRadiusAndRespectsBounds() {
        for (int max : new int[] {1, 2, 3, 5, 8}) {
            int value = 0;
            for (int i = 1; i <= max; i++) {
                value = ModuleWidgets.step(value, max, true);
                assertEquals(i, value);
            }
            assertEquals(max, ModuleWidgets.step(value, max, true));
            for (int i = max - 1; i >= 0; i--) {
                value = ModuleWidgets.step(value, max, false);
                assertEquals(i, value);
            }
            assertEquals(0, ModuleWidgets.step(value, max, false));
        }
    }

    @Test void keyboardAllowsPreciseSpeedAndZeroCeilings() {
        assertEquals(10240, ModuleWidgets.step(10239, 32000, true));
        assertEquals(10239, ModuleWidgets.step(10240, 32000, false));
        assertEquals(0, ModuleWidgets.step(0, 0, true));
        assertEquals(0, ModuleWidgets.step(0, 0, false));
    }

    @Test void accentsKeepTheirRgbWhileChangingOpacity() {
        assertEquals(0x7855CFFF, ModuleWidgets.tint(0xFF55CFFF, 120));
        assertEquals(0x0055CFFF, ModuleWidgets.tint(0xFF55CFFF, 0));
        assertEquals(0xFF55CFFF, ModuleWidgets.tint(0x0055CFFF, 255));
    }

    @Test void opacityIsClampedWithoutCorruptingTierColor() {
        assertEquals(0x00FFD45A, ModuleWidgets.tint(0xFFFFD45A, -100));
        assertEquals(0xFFFFD45A, ModuleWidgets.tint(0xFFFFD45A, 999));
    }
}
