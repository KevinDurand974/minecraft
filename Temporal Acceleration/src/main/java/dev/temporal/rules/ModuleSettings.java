package dev.temporal.rules;

/** Immutable per-module controls. Server tier settings are ceilings, not client-supplied authority. */
public record ModuleSettings(int tier, int horizontalRadius, int verticalRadius, int speedPercent) {
    public static final int TIER_COUNT = 5;
    public static final int CREATIVE_TIER = 5;
    public static final int PROTECTION_TIER = 6;
    public static final int PROTECTOR_TIER = 7;
    public static final int VARIANT_COUNT = 8;
    public static boolean blocksAcceleration(int tier) { return tier == PROTECTION_TIER || tier == PROTECTOR_TIER; }
    public static int minimumSpeed(int tier) { return blocksAcceleration(tier) ? 0 : SpeedControl.MIN; }
    public static boolean isProtector(int tier) { return tier == PROTECTOR_TIER; }
    public static int minimumRadius(int tier) { return isProtector(tier) ? 1 : 0; }
    public static boolean isCreative(int tier) { return tier == CREATIVE_TIER; }
    public ModuleSettings {
        if (tier < 0 || tier >= VARIANT_COUNT || horizontalRadius < 0 || horizontalRadius > AccelerationLimits.MAX_BLOCK_RADIUS
                || verticalRadius < 0 || verticalRadius > AccelerationLimits.MAX_BLOCK_RADIUS
                || speedPercent < 0 || speedPercent > AccelerationLimits.MAX_BLOCK_SPEED_PERCENT) {
            throw new IllegalArgumentException("Invalid accelerator module settings");
        }
        // Keep old saved-data/network codecs readable: sub-baseline sources remain non-accelerating.
        speedPercent = Math.max(minimumSpeed(tier), speedPercent);
    }

    /** Convenience for uniform areas, including legacy settings. */
    public ModuleSettings(int tier, int radius, int speedPercent) { this(tier, radius, radius, speedPercent); }

    public ModuleSettings limitedTo(int maxRadius, int maxSpeed) { return limitedTo(maxRadius, maxRadius, maxSpeed); }

    public ModuleSettings limitedTo(int maxHorizontal, int maxVertical, int maxSpeed) {
        return new ModuleSettings(tier, Math.min(horizontalRadius, Math.clamp(maxHorizontal, 0, 16)),
                Math.min(verticalRadius, Math.clamp(maxVertical, 0, 16)),
                Math.min(speedPercent, Math.clamp(maxSpeed, minimumSpeed(tier), AccelerationLimits.MAX_BLOCK_SPEED_PERCENT)));
    }

    public ModuleArea area() { return new ModuleArea(horizontalRadius, verticalRadius); }
    public int side() { return area().width(); }
    public int volume() { return area().volume(); }

    public static int color(int tier) {
        return switch (tier) {
            case 0 -> 0xFFFFA450;
            case 1 -> 0xFF55CFFF;
            case 2 -> 0xFF75DA85;
            case 3 -> 0xFFCB80FF;
            case 4 -> 0xFFFFD45A;
            case CREATIVE_TIER -> 0xFFE891F4;
            case PROTECTION_TIER, PROTECTOR_TIER -> 0xFF8EA9B8;
            default -> throw new IllegalArgumentException("Invalid module tier");
        };
    }
}
