package dev.temporal.config;

import dev.temporal.rules.AccelerationRange;
import dev.temporal.rules.AccelerationLimits;
import java.util.List;
import dev.temporal.rules.BlockExclusions;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server-owned settings, also used by the integrated single-player server.
 * Do not read values until NeoForge has loaded the server configuration.
 */
public final class ServerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue MODULES_ENABLED;
    public static final ModConfigSpec.BooleanValue CLOCK_TICKER_ENABLED;
    public static final ModConfigSpec.BooleanValue CREATIVE_CLOCK_ENABLED;
    public static final ModConfigSpec.BooleanValue CREATIVE_MODULE_ENABLED;
    public static final ModConfigSpec.BooleanValue MACHINES;
    public static final ModConfigSpec.BooleanValue CROPS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    public static final List<Tier> TIERS;
    public static final ModConfigSpec.IntValue CAPACITY_TICKS;
    public static final ModConfigSpec.IntValue INITIAL_BALANCE_TICKS;
    public static final ModConfigSpec.IntValue ACCUMULATION_PER_SECOND;
    public static final ModConfigSpec.IntValue EFFECT_DURATION_SECONDS;
    public static final ModConfigSpec.ConfigValue<Integer> MIN_MULTIPLIER;
    public static final ModConfigSpec.ConfigValue<Integer> MAX_MULTIPLIER;
    public static final ModConfigSpec.IntValue MAX_EXTRA_TICKS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_SCANNED_POSITIONS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_COMBINED_SPEED_PERCENT;
    public static final ModConfigSpec.IntValue CONTROLLER_RF_BASE;
    public static final ModConfigSpec.IntValue CONTROLLER_RF_EXPANSION_PERCENT;
    public static final ModConfigSpec.IntValue CONTROLLER_RF_RANGE_PERCENT;
    public static final ModConfigSpec.IntValue CONTROLLER_RF_SPEED_MULTIPLIER;
    public static final ModConfigSpec.IntValue CONTROLLER_RF_CREATIVE_MULTIPLIER;
    public static final ModConfigSpec.IntValue GENERATOR_RF_PER_TICK;
    public static final ModConfigSpec SPEC;

    static {
        BUILDER.comment("Gameplay rules owned by the server. Block speeds are total percentages (100 = normal).",
                "Initial balancing values are provisional.")
                .push("targets");
        MACHINES = BUILDER.comment("Accelerate ticking block entities. Third-party machines require testing.")
                .define("machines", true);
        CROPS = BUILDER.comment("Accelerate crop random ticks separately from machine ticks.")
                .define("crops", true);
        BLACKLIST = BUILDER.comment("Blocks excluded from all acceleration: block ID, #block_tag, or modid:*.",
                "Examples: minecraft:dirt, #minecraft:logs, examplemod:*.",
                "Tags are block tags, resolved live. Unknown tags or mods match nothing.",
                "Renamed from excludedBlocks: copy existing custom entries to blacklist.",
                "A module host is eligible only when not blacklisted.")
                .defineListAllowEmpty("blacklist", List.of("minecraft:dirt", "minecraft:grass_block"), () -> "minecraft:furnace",
                        value -> value instanceof String entry && BlockExclusions.valid(entry));
        BUILDER.pop();

        BUILDER.comment("Free face-mounted modules. Five numbered tiers; values are per-module ceilings.",
                "New modules start at 100% speed (clamped to the tier ceiling) and radius zero.",
                "Radius 0 targets the host only; radius 16 describes a centered 33x33x33 cube.")
                .push("blocks");
        MODULES_ENABLED = BUILDER.comment("Enable module installation, configuration and acceleration.",
                "Disabled modules remain saved and can still be removed with the wrench.")
                .define("enabled", true);
        TIERS = List.of(tier("tier1", 1, 400), tier("tier2", 2, 1800), tier("tier3", 3, 4200),
                tier("tier4", 5, 10240), tier("tier5", 8, 32000));
        BUILDER.pop();

        BUILDER.comment("Clock Ticker. Stored time uses game ticks: 20 ticks = 1 second at normal TPS.")
                .push("clock");
        CLOCK_TICKER_ENABLED = BUILDER.comment("Enable Clock Ticker use, time accumulation and initial credit.",
                "Disabling refunds unused active effects; existing balances and items are preserved.")
                .define("enabled", true);
        CAPACITY_TICKS = BUILDER.comment("Maximum stored time as a non-negative signed 32-bit tick count.",
                "Default: 30 days at 20 TPS. Technical maximum: 2147483647 ticks.")
                .defineInRange("capacityTicks", AccelerationLimits.DEFAULT_RESERVOIR_CAPACITY_TICKS,
                        1, AccelerationLimits.MAX_RESERVOIR_TICKS);
        INITIAL_BALANCE_TICKS = BUILDER.comment("One-time starting balance per character, in stored ticks (20 ticks = 1 second). Default 0.",
                "On first login without a previous initial-credit marker, top up to this balance, capped by capacity.",
                "Freely spendable down to zero. Never refilled on reconnect, death, dimension change or receiving another item.",
                "Existing unmarked accounts also receive this one-time minimum; higher existing balances are preserved.")
                .defineInRange("initialBalanceTicks", 0, 0, AccelerationLimits.MAX_RESERVOIR_TICKS);
        ACCUMULATION_PER_SECOND = BUILDER.comment("Stored ticks earned per 20 game ticks while eligible.",
                "Earned in a connected living player's inventory; no offline or container accumulation. 0 disables accumulation.")
                .defineInRange("accumulationPerSecond", 20, 0, 1_200);
        EFFECT_DURATION_SECONDS = BUILDER.comment("Prepaid duration per activation or speed change, in simulated seconds.",
                "Cost = duration x total multiplier. Unused old time is credited before charging the new duration.")
                .defineInRange("effectDurationSeconds", 30, 1, 3600);
        MIN_MULTIPLIER = BUILDER.comment("First use on an inactive target starts at this total speed.",
                "Allowed: 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024.")
                .define("minMultiplier", 2, value -> value instanceof Integer speed && AccelerationRange.isAllowedMultiplier(speed));
        MAX_MULTIPLIER = BUILDER.comment("Repeated uses double target speed up to this ceiling; default 256, hard maximum 1024.",
                "Only powers of two are allowed. If smaller than minMultiplier, the effective ceiling is minMultiplier.",
                "Changing speed resets the duration; at the ceiling, another use has no effect.")
                .define("maxMultiplier", 256, value -> value instanceof Integer speed && AccelerationRange.isAllowedMultiplier(speed));
        BUILDER.pop();

        BUILDER.comment("Recipe-free creative variants. Global clock/blocks switches still take priority.")
                .push("creative");
        CREATIVE_CLOCK_ENABLED = BUILDER.comment("Enable the unlimited-time Clock Ticker, including in creative mode.",
                "Disabling cancels its active effects without granting refundable time.")
                .define("clockEnabled", true);
        CREATIVE_MODULE_ENABLED = BUILDER.comment("Enable the creative module, including in creative mode.",
                "Technical ceilings: radius 16, speed 128000%. Starts at radius 0 and speed 100%.",
                "Disabled installed modules remain saved and recoverable with the wrench.")
                .define("modulesEnabled", true);
        BUILDER.pop();

        BUILDER.comment("Shared performance protection for all module sources and Clock Ticker effects.")
                .push("safety");
        MAX_EXTRA_TICKS_PER_LEVEL = BUILDER.comment("Shared extra-tick budget per server level per game tick.",
                "0 disables additional ticks. This limit does not bound zone scanning work.")
                .defineInRange("maxExtraTicksPerLevel", 20_480, 0, 65_536);
        MAX_SCANNED_POSITIONS_PER_LEVEL = BUILDER.comment("Shared zone-scanning budget per server level and game tick.",
                "0 disables scanning. Large/many zones are scanned incrementally, reducing effective acceleration.")
                .defineInRange("maxScannedPositionsPerLevel", 131_072, 0, 262_144);
        MAX_COMBINED_SPEED_PERCENT = BUILDER.comment("Ceiling for additive total block speed percentages on one target.",
                "200% plus 400% gives 600%. Default and absolute ceiling 128000%.",
                "100 disables extra ticks. Shared scan/tick budgets can further reduce effective speed.")
                .defineInRange("maxCombinedSpeedPercent", AccelerationLimits.DEFAULT_MAX_BLOCK_SPEED_PERCENT,
                        AccelerationLimits.NORMAL_SPEED_PERCENT, AccelerationLimits.MAX_BLOCK_SPEED_PERCENT);
        BUILDER.pop();
        BUILDER.comment("NeoForge Energy (RF/FE). Controller: 10M RF buffer, total input 1M RF per simulated tick.").push("energy");
        CONTROLLER_RF_BASE = BUILDER.defineInRange("controllerBaseRfPerTick", 10_000, 0, 1_000_000);
        CONTROLLER_RF_EXPANSION_PERCENT = BUILDER.defineInRange("expansionPenaltyPercent", 25, 0, 1000);
        CONTROLLER_RF_RANGE_PERCENT = BUILDER.defineInRange("rangePenaltyPercent", 15, 0, 1000);
        CONTROLLER_RF_SPEED_MULTIPLIER = BUILDER.defineInRange("speedBoosterMultiplier", 2, 1, 8);
        CONTROLLER_RF_CREATIVE_MULTIPLIER = BUILDER.comment("Replaces the normal speed multiplier; does not make power free.")
                .defineInRange("creativeSpeedMultiplier", 32, 1, 4096);
        GENERATOR_RF_PER_TICK = BUILDER.comment("Generation and total output per simulated tick. Vanilla fuel durations, no temporal acceleration.")
                .defineInRange("generatorRfPerTick", 80, 1, 10_000);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private ServerConfig() {}

    private static Tier tier(String name, int radius, int speedPercent) {
        BUILDER.push(name);
        var horizontalValue = BUILDER.comment("Maximum horizontal radius on X and Z: 0..16.",
                "Replaces radius: copy custom legacy radius to horizontalRadius and verticalRadius.")
                .defineInRange("horizontalRadius", radius, 0, AccelerationLimits.MAX_BLOCK_RADIUS);
        var verticalValue = BUILDER.comment("Maximum vertical radius on Y: 0..16; independent of X/Z.")
                .defineInRange("verticalRadius", radius, 0, AccelerationLimits.MAX_BLOCK_RADIUS);
        var speedValue = BUILDER.comment("Total speed percent including normal 100%; 150 means x1.5.",
                "Minimum effective speed is 100% (normal speed, no extra ticks).",
                "Legacy values below 100 are read as 100; retained in the file range for safe migration.",
                "The shared maxCombinedSpeedPercent ceiling also applies to a single source.")
                .defineInRange("speedPercent", speedPercent, 0,
                        AccelerationLimits.MAX_BLOCK_SPEED_PERCENT);
        BUILDER.pop();
        return new Tier(name, horizontalValue, verticalValue, speedValue);
    }

    public static boolean moduleEnabled(int tier) {
        if (dev.temporal.rules.ModuleSettings.blocksAcceleration(tier)) return true;
        return MODULES_ENABLED.getAsBoolean()
                && (!dev.temporal.rules.ModuleSettings.isCreative(tier) || CREATIVE_MODULE_ENABLED.getAsBoolean());
    }

    public static int moduleMaxHorizontalRadius(int tier) {
        if (dev.temporal.rules.ModuleSettings.blocksAcceleration(tier)) return dev.temporal.rules.ModuleSettings.isProtector(tier) ? AccelerationLimits.MAX_BLOCK_RADIUS : 0;
        return dev.temporal.rules.ModuleSettings.isCreative(tier)
                ? AccelerationLimits.MAX_BLOCK_RADIUS : TIERS.get(tier).horizontalRadius().getAsInt();
    }

    public static int moduleMaxVerticalRadius(int tier) {
        if (dev.temporal.rules.ModuleSettings.blocksAcceleration(tier)) return dev.temporal.rules.ModuleSettings.isProtector(tier) ? AccelerationLimits.MAX_BLOCK_RADIUS : 0;
        return dev.temporal.rules.ModuleSettings.isCreative(tier)
                ? AccelerationLimits.MAX_BLOCK_RADIUS : TIERS.get(tier).verticalRadius().getAsInt();
    }

    public static int moduleMaxSpeed(int tier) {
        if (dev.temporal.rules.ModuleSettings.blocksAcceleration(tier)) return 0;
        return dev.temporal.rules.ModuleSettings.isCreative(tier)
                ? AccelerationLimits.MAX_BLOCK_SPEED_PERCENT : Math.max(100, TIERS.get(tier).speedPercent().getAsInt());
    }

    public static AccelerationRange reservoirRange() {
        return new AccelerationRange(MIN_MULTIPLIER.get(), MAX_MULTIPLIER.get());
    }

    public record Tier(String name, ModConfigSpec.IntValue horizontalRadius,
            ModConfigSpec.IntValue verticalRadius, ModConfigSpec.IntValue speedPercent) {}

}
