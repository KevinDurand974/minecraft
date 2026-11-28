package dev.temporal.rules;

/** Integer-only balancing; the creative multiplier replaces, never multiplies, normal boosters. */
public final class MachinePower {
    public static final int CONTROLLER_CAPACITY = 10_000_000;
    public static final int CONTROLLER_INPUT = 1_000_000;
    public static final int GENERATOR_CAPACITY = 100_000;
    public static final int GENERATOR_RATE = 80;

    public static int controllerCost(int base, int expansions, int extenders, int boosters, boolean creative) {
        return controllerCost(base, expansions, extenders, boosters, creative, 25, 15, 2, 32);
    }

    public static int controllerCost(int base, int expansions, int extenders, int boosters, boolean creative,
                                     int expansionPercent, int rangePercent, int speedMultiplier, int creativeMultiplier) {
        long percent = 100L + Math.clamp(expansionPercent, 0, 1000) * (long) Math.clamp(expansions, 0, 2)
                + Math.clamp(rangePercent, 0, 1000) * (long) Math.clamp(extenders, 0, 4);
        long multiplier = 1;
        if (creative) multiplier = Math.clamp(creativeMultiplier, 1, 4096);
        else for (int i = 0; i < Math.clamp(boosters, 0, 4); i++) multiplier *= Math.clamp(speedMultiplier, 1, 8);
        return (int) Math.min(Integer.MAX_VALUE, (Math.max(0L, base) * percent * multiplier + 99) / 100);
    }

    /** Additive 5% reductions of the final draw, rounded up so positive costs never become free. */
    public static int efficientCost(int cost, int upgrades) {
        int percent = 100 - 5 * Math.clamp(upgrades, 0, ControllerRules.MAX_EFFICIENCY_UPGRADES);
        return (int) ((Math.max(0L, cost) * percent + 99) / 100);
    }

    private MachinePower() {}
}
