package dev.forgingtier.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (synced to clients, so JEI shows exactly what the server accepts).
 * Read through the accessors: they fall back to defaults before the config is loaded.
 */
public final class ForgingConfig {
    public static final List<String> DEFAULT_TOOL_TYPES = List.of("pickaxe", "axe", "shovel", "hoe", "sword", "spear");

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.BooleanValue DISCOVER_UNKNOWN;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TOOL_TYPES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_ITEMS;
    private static final ModConfigSpec.DoubleValue XP_MULTIPLIER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Master switch for anvil upgrades.").define("enabled", true);
        DISCOVER_UNKNOWN = b.comment(
                        "Detect modded tool sets that have no tier file: any '<ns>:<material>_<tool type>' item",
                        "whose material has a non-empty 'c:storage_blocks/<material>' tag. Their rank is",
                        "estimated from tool durability compared to the known tiers.")
                .define("discoverUnknownMaterials", true);
        TOOL_TYPES = b.comment(
                        "Tool/weapon kinds matched by name suffix ('<material>_<type>'). An item only upgrades",
                        "into the same kind (pickaxe -> pickaxe). Add e.g. 'paxel' or 'hammer' for modded kinds.")
                .defineList("toolTypes", DEFAULT_TOOL_TYPES, () -> "pickaxe", o -> o instanceof String s && !s.isBlank());
        EXCLUDED_ITEMS = b.comment("Item ids that can never be upgraded nor produced, e.g. [\"minecraft:golden_sword\"].")
                .defineList("excludedItems", List.of(), () -> "minecraft:stone_pickaxe", o -> o instanceof String);
        XP_MULTIPLIER = b.comment("Multiplier applied to every tier's level cost (result is clamped to 1..39).")
                .defineInRange("xpCostMultiplier", 1.0, 0.0, 10.0);
        SPEC = b.build();
    }

    private ForgingConfig() {}

    public static boolean enabled() {
        return SPEC.isLoaded() ? ENABLED.getAsBoolean() : true;
    }

    public static boolean discoverUnknown() {
        return SPEC.isLoaded() ? DISCOVER_UNKNOWN.getAsBoolean() : true;
    }

    public static List<String> toolTypes() {
        return SPEC.isLoaded() ? List.copyOf(TOOL_TYPES.get()) : DEFAULT_TOOL_TYPES;
    }

    public static List<String> excludedItems() {
        return SPEC.isLoaded() ? List.copyOf(EXCLUDED_ITEMS.get()) : List.of();
    }

    public static double xpMultiplier() {
        return SPEC.isLoaded() ? XP_MULTIPLIER.getAsDouble() : 1.0;
    }
}
