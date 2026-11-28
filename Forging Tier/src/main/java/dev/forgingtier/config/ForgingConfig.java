package dev.forgingtier.config;

import dev.forgingtier.tier.ToolTypes;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (synced to clients, so JEI shows exactly what the server accepts).
 * Read through the accessors: they fall back to defaults before the config is loaded.
 */
public final class ForgingConfig {
    public static final int DEFAULT_LEVEL_COST = 5;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue LEVEL_COST;
    private static final ModConfigSpec.BooleanValue DISCOVER_UNKNOWN;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TOOL_TYPES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_ITEMS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Master switch for anvil upgrades.").define("enabled", true);
        LEVEL_COST = b.comment("Anvil level cost of every upgrade (a tier file may override it with \"xp_cost\").")
                .defineInRange("levelCost", DEFAULT_LEVEL_COST, 1, 39);
        DISCOVER_UNKNOWN = b.comment(
                        "Detect modded tool sets that have no tier file: any '<ns>:<material>_<tool type>' item",
                        "whose material has a non-empty 'c:storage_blocks/<material>' tag. Their rank is",
                        "estimated from tool durability compared to the known tiers.")
                .define("discoverUnknownMaterials", true);
        TOOL_TYPES = b.comment(
                        "Tool/weapon kinds matched by item-name suffix ('<material>_<suffix>'). An item only upgrades",
                        "into the same kind. 'pickaxe|pick' = kind 'pickaxe', also matching the alias suffix 'pick'.")
                .defineList("toolTypes", ToolTypes.DEFAULTS, () -> "pickaxe", o -> o instanceof String s && !s.isBlank());
        EXCLUDED_ITEMS = b.comment("Item ids that can never be upgraded nor produced, e.g. [\"minecraft:golden_sword\"].")
                .defineList("excludedItems", List.of(), () -> "minecraft:stone_pickaxe", o -> o instanceof String);
        SPEC = b.build();
    }

    private ForgingConfig() {}

    public static boolean enabled() {
        return SPEC.isLoaded() ? ENABLED.getAsBoolean() : true;
    }

    public static int levelCost() {
        return SPEC.isLoaded() ? LEVEL_COST.getAsInt() : DEFAULT_LEVEL_COST;
    }

    public static boolean discoverUnknown() {
        return SPEC.isLoaded() ? DISCOVER_UNKNOWN.getAsBoolean() : true;
    }

    public static ToolTypes toolTypes() {
        return ToolTypes.parse(SPEC.isLoaded() ? List.copyOf(TOOL_TYPES.get()) : ToolTypes.DEFAULTS);
    }

    public static List<String> excludedItems() {
        return SPEC.isLoaded() ? List.copyOf(EXCLUDED_ITEMS.get()) : List.of();
    }
}
