package dev.temporal.rules;

/** Rules of the nine-link controller. Targeted sources never scan its entire reach cube. */
public final class ControllerRules {
    public static final int BASE_SLOTS = 9;
    public static final int SLOTS = 27;
    public static final int UPGRADE_SLOTS = 4;
    public static final int INVENTORY_SIZE = SLOTS + UPGRADE_SLOTS;
    public static final int RADIUS = 16;
    public static final int MAX_EXPANSIONS = 2;
    public static final int MAX_EXTENDERS = 4;
    public static final int MAX_SPEED_BOOSTERS = 4;
    public static final int MAX_EFFICIENCY_UPGRADES = 5;

    public static int speedTier(int boosters, boolean creative) {
        return creative ? ModuleSettings.CREATIVE_TIER : Math.clamp(boosters, 0, MAX_SPEED_BOOSTERS);
    }

    public static int slots(int expansions) { return BASE_SLOTS * (1 + Math.clamp(expansions, 0, MAX_EXPANSIONS)); }
    public static int radius(int extenders) { return RADIUS + 8 * Math.clamp(extenders, 0, MAX_EXTENDERS); }
    public static final int INITIAL_SPEED = 100;

    public static boolean inRange(int machineX, int machineY, int machineZ, int targetX, int targetY, int targetZ) {
        return inRange(machineX, machineY, machineZ, targetX, targetY, targetZ, RADIUS);
    }

    public static boolean inRange(int machineX, int machineY, int machineZ, int targetX, int targetY, int targetZ, int radius) {
        return radius >= 0 && Math.abs((long) targetX - machineX) <= radius
                && Math.abs((long) targetY - machineY) <= radius
                && Math.abs((long) targetZ - machineZ) <= radius;
    }

    public static int speed(int requested, int configuredTierCeiling) {
        int ceiling = Math.clamp(configuredTierCeiling, SpeedControl.MIN, AccelerationLimits.MAX_BLOCK_SPEED_PERCENT);
        return SpeedControl.clamp(requested, ceiling);
    }

    public static boolean validSlot(int slot) { return slot >= 0 && slot < SLOTS; }

    private ControllerRules() {}
}
