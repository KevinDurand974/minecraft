package dev.forgingtier.tier;

import java.util.List;

/** Minecraft-free arithmetic behind upgrades, kept separate so it can be unit tested. */
public final class UpgradeMath {
    /** Anvil refuses (shows "Too Expensive!") at 40 levels for non-creative players. */
    public static final int MAX_XP_COST = 39;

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

    /** Default level cost when a tier file does not specify one. */
    public static int defaultXpCost(int rank) {
        return clampXp((int) Math.round(rank / 40.0));
    }

    public static int clampXp(int cost) {
        return Math.max(1, Math.min(MAX_XP_COST, cost));
    }

    /** A known tier used as a reference point when ranking an auto-discovered material. */
    public record Anchor(int rank, int durability) {}

    /**
     * Places a material that has no tier file between the known tiers, by comparing tool durability.
     * Anchors must be sorted by rank; anchors whose durability does not increase are ignored
     * (gold is weaker than wood, so it cannot serve as a reference).
     */
    public static int interpolateRank(List<Anchor> anchorsByRank, int durability) {
        List<Anchor> ladder = new java.util.ArrayList<>();
        for (Anchor anchor : anchorsByRank) {
            if (ladder.isEmpty() || anchor.durability() > ladder.getLast().durability()) ladder.add(anchor);
        }
        if (ladder.isEmpty()) return 0;
        if (durability <= ladder.getFirst().durability()) {
            return durability == ladder.getFirst().durability() ? ladder.getFirst().rank() : ladder.getFirst().rank() - 50;
        }
        for (int i = 1; i < ladder.size(); i++) {
            Anchor lo = ladder.get(i - 1);
            Anchor hi = ladder.get(i);
            if (durability == hi.durability()) return hi.rank();
            if (durability < hi.durability()) {
                double t = (double) (durability - lo.durability()) / (hi.durability() - lo.durability());
                int rank = lo.rank() + (int) Math.round(t * (hi.rank() - lo.rank()));
                // Strictly between its neighbours, so it is neither equal to nor above either of them.
                return Math.max(lo.rank() + 1, Math.min(hi.rank() - 1, rank));
            }
        }
        return ladder.getLast().rank() + 50;
    }
}
