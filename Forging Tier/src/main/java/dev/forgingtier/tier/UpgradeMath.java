package dev.forgingtier.tier;

import java.util.List;

/** Minecraft-free arithmetic behind upgrades, kept separate so it can be unit tested. */
public final class UpgradeMath {
    /** Anvil refuses (shows "Too Expensive!") at 40 levels for non-creative players. */
    public static final int MAX_XP_COST = 39;

    /** Gap left above the strongest / below the weakest known tier. */
    static final int EDGE_GAP = 50;

    private UpgradeMath() {}

    /**
     * Carries the wear ratio of the old tool over to the new one: a half-worn iron pickaxe becomes a
     * half-worn diamond pickaxe. Never breaks the result (at most {@code newMax - 1}).
     */
    public static int scaledDamage(int oldDamage, int oldMax, int newMax) {
        if (oldMax <= 0 || newMax <= 0 || oldDamage <= 0) return 0;
        double ratio = Math.min(1.0, (double) oldDamage / oldMax);
        int damage = (int) Math.round(ratio * newMax);
        return Math.max(0, Math.min(newMax - 1, damage));
    }

    public static int clampXp(int cost) {
        return Math.max(1, Math.min(MAX_XP_COST, cost));
    }

    /**
     * Item stats in order of importance, compared lexicographically: the first stat that differs decides
     * (e.g. tools: energy, mining level, attack, mining speed, durability). Higher is better.
     */
    public record StatKey(List<Double> values) implements Comparable<StatKey> {
        public static StatKey of(double... values) {
            return new StatKey(java.util.Arrays.stream(values).boxed().toList());
        }

        @Override
        public int compareTo(StatKey other) {
            int n = Math.min(values.size(), other.values.size());
            for (int i = 0; i < n; i++) {
                double a = values.get(i), b = other.values.get(i);
                if (Math.abs(a - b) > 1e-6 * Math.max(1.0, Math.max(Math.abs(a), Math.abs(b))))
                    return a < b ? -1 : 1;
            }
            return 0;
        }
    }

    /** A known tier and the stats of its reference item. */
    public record Ranked(int rank, StatKey key) {}

    /**
     * Places a material that has no tier file among the known tiers: above every tier whose item is weaker, below
     * every tier whose item is stronger, and on the same rank as a tier whose item has the same stats.
     * Known ranks need not follow their stats (gold is ranked above wood but mines like it).
     */
    public static int rankAmong(List<Ranked> known, StatKey key) {
        Integer lower = null, upper = null;
        for (Ranked tier : known) {
            int cmp = tier.key().compareTo(key);
            if (cmp == 0) return tier.rank();
            if (cmp < 0) lower = lower == null ? tier.rank() : Math.max(lower, tier.rank());
            else upper = upper == null ? tier.rank() : Math.min(upper, tier.rank());
        }
        if (lower == null && upper == null) return 0;
        if (upper == null) return lower + EDGE_GAP;
        if (lower == null) return upper - EDGE_GAP;
        return upper - lower > 1 ? lower + (upper - lower) / 2 : lower + 1;
    }
}
