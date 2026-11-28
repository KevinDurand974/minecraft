package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class ModuleSettingsTest {
    @Test void fiveNumberedTiersAreValidAndHaveDistinctOpaqueColors() {
        var colors = new HashSet<Integer>();
        for (int tier = 0; tier < 5; tier++) {
            assertEquals(tier, new ModuleSettings(tier, 0, 100).tier());
            int color = ModuleSettings.color(tier);
            assertEquals(0xFF, color >>> 24);
            assertTrue(colors.add(color));
        }
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(-1, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(8, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> ModuleSettings.color(8));
    }

    @Test void creativeIsASeparateVariantWithTechnicalCeilingsAndNormalDefaults() {
        assertEquals(5, ModuleSettings.TIER_COUNT);
        assertEquals(8, ModuleSettings.VARIANT_COUNT);
        assertTrue(ModuleSettings.isCreative(ModuleSettings.CREATIVE_TIER));
        var initial = new ModuleSettings(ModuleSettings.CREATIVE_TIER, 0, 100);
        assertEquals(1, initial.volume());
        var maximum = new ModuleSettings(ModuleSettings.CREATIVE_TIER, 16, 128000);
        assertEquals(35937, maximum.volume());
        assertEquals(maximum, maximum.limitedTo(16, 128000));
        assertEquals(0xFFE891F4, ModuleSettings.color(ModuleSettings.CREATIVE_TIER));
    }

    @Test void radiusZeroTargetsOneHostAndSixteenCoversThirtyThreeCubed() {
        assertEquals(1, new ModuleSettings(0, 0, 200).side());
        assertEquals(1, new ModuleSettings(0, 0, 200).volume());
        assertEquals(33, new ModuleSettings(4, 16, 3200).side());
        assertEquals(35937, new ModuleSettings(4, 16, 3200).volume());
    }

    @Test void settingsRejectOutsideTechnicalLimits() {
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(0, -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(0, 17, 100));
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new ModuleSettings(0, 0, 128001));
        assertEquals(128000, new ModuleSettings(4, 16, 128000).speedPercent());
    }

    @Test void legacySubBaselineSettingsMigrateToNormalSpeedWithoutAddingTicks() {
        for (int tier = 0; tier <= ModuleSettings.CREATIVE_TIER; tier++) {
            for (int legacy : new int[] {0, 40, 99, 100}) {
                var disabled = new ModuleSettings(tier, 0, legacy);
                assertEquals(100, disabled.speedPercent());
                assertEquals(disabled, disabled.limitedTo(8, 32000));
                assertEquals(0, TickWork.machineTickCalls(disabled.speedPercent(), 20480, 0));
                assertEquals(0, TickWork.randomTickCalls(disabled.speedPercent(), 4096, 0, 20480));
            }
        }
        assertEquals(100, new ModuleSettings(4, 8, 32000).limitedTo(8, 0).speedPercent());
        assertEquals(0, new ModuleSettings(ModuleSettings.PROTECTION_TIER, 0, 0).speedPercent());
        assertEquals(0, new ModuleSettings(ModuleSettings.PROTECTOR_TIER, 1, 0).speedPercent());
    }

    @Test void newTierCeilingsPreserveAllSelectableExtremes() {
        int[] radius = {1, 2, 3, 5, 8};
        int[] speed = {400, 1800, 4200, 10240, 32000};
        for (int tier = 0; tier < ModuleSettings.TIER_COUNT; tier++) {
            var maximum = new ModuleSettings(tier, radius[tier], speed[tier]);
            assertEquals(maximum, maximum.limitedTo(radius[tier], speed[tier]));
            assertEquals(maximum, new ModuleSettings(tier, 16, 128000).limitedTo(radius[tier], speed[tier]));
            assertEquals((2 * radius[tier] + 1) * (2 * radius[tier] + 1) * (2 * radius[tier] + 1), maximum.volume());
        }
    }

    @Test void serverCeilingsClampWithoutRaisingUserChoices() {
        var settings = new ModuleSettings(4, 16, 3200);
        assertEquals(new ModuleSettings(4, 4, 800), settings.limitedTo(4, 800));
        assertEquals(new ModuleSettings(4, 0, 100), settings.limitedTo(-10, -10));
        assertEquals(settings, settings.limitedTo(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(new ModuleSettings(1, 0, 150), new ModuleSettings(1, 0, 150).limitedTo(16, 64000));
        assertEquals(settings, new ModuleSettings(4, 16, 3200));
    }
}
