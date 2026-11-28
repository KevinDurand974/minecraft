package dev.temporal.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Visual preferences only: never used to decide server gameplay. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue PARTICLES = BUILDER
            .comment("Show subtle auras around active module hosts and Clock Ticker targets within 32 blocks. Cosmetic only.")
            .define("particles", true);
    public static final ModConfigSpec.BooleanValue SHOW_ZONES = BUILDER
            .comment("Allow private accelerator module zone outlines, toggled with the wrench screen.")
            .define("showZones", true);
    public static final ModConfigSpec.BooleanValue SHOW_TARGET_SPEED = BUILDER
            .comment("Show the multiplier directly on the six faces of reservoir targets (within 32 blocks).")
            .define("showTargetSpeed", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
