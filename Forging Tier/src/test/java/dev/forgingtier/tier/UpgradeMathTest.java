package dev.forgingtier.tier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.forgingtier.tier.UpgradeMath.Ranked;
import dev.forgingtier.tier.UpgradeMath.StatKey;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpgradeMathTest {
    // Vanilla pickaxe durabilities with the ranks shipped in the default tier files.
    /** Vanilla pickaxes: energy, mining level (minus refused blocks), attack, speed, durability. */
    private static final List<Ranked> VANILLA = List.of(
            new Ranked(0, StatKey.of(0, -30, 1, 2, 59)),     // wood
            new Ranked(50, StatKey.of(0, -30, 1, 12, 32)),   // gold: mines like wood, but faster
            new Ranked(100, StatKey.of(0, -20, 2, 4, 131)),  // stone
            new Ranked(200, StatKey.of(0, -20, 2, 5, 190)),  // copper
            new Ranked(300, StatKey.of(0, -10, 3, 6, 250)),  // iron
            new Ranked(400, StatKey.of(0, -5, 4, 8, 1561)),  // diamond
            new Ranked(500, StatKey.of(0, 0, 5, 9, 2031)));  // netherite

    @Test
    void freshToolStaysFresh() {
        assertEquals(0, UpgradeMath.scaledDamage(0, 250, 1561));
    }

    @Test
    void wearRatioIsKept() {
        assertEquals(781, UpgradeMath.scaledDamage(125, 250, 1561)); // 50 %
        assertEquals(113, UpgradeMath.scaledDamage(59, 131, 250)); // 45 % of 250
    }

    @Test
    void almostBrokenToolIsNotBrokenAfterUpgrade() {
        assertEquals(1560, UpgradeMath.scaledDamage(250, 250, 1561));
    }

    @Test
    void xpCostIsClamped() {
        assertEquals(1, UpgradeMath.clampXp(0));
        assertEquals(5, UpgradeMath.clampXp(5));
        assertEquals(39, UpgradeMath.clampXp(100));
    }

    @Test
    void miningLevelComesFirst() {
        // mines like iron but slower and weaker than copper: still above copper, below diamond
        int rank = UpgradeMath.rankAmong(VANILLA, StatKey.of(0, -10, 1, 3, 100));
        assertTrue(rank > 200 && rank < 400, "rank " + rank);
    }

    @Test
    void laterStatsBreakTies() {
        // copper-level mining, more attack than copper, less than iron's level: between copper and iron
        int rank = UpgradeMath.rankAmong(VANILLA, StatKey.of(0, -20, 3, 5, 200));
        assertTrue(rank > 200 && rank < 300, "rank " + rank);
    }

    @Test
    void equalStatsGetSameRank() {
        assertEquals(300, UpgradeMath.rankAmong(VANILLA, StatKey.of(0, -10, 3, 6, 250)));
    }

    @Test
    void energyBeatsAnyDurabilityTool() {
        // a weak energy tool still goes above netherite
        assertEquals(550, UpgradeMath.rankAmong(VANILLA, StatKey.of(1, -20, 1, 2, 10_000)));
    }

    @Test
    void weakerThanEverythingGoesBelow() {
        assertEquals(-50, UpgradeMath.rankAmong(VANILLA, StatKey.of(0, -40, 0, 1, 10)));
    }

    @Test
    void knownRanksOutOfStatOrderStillGiveARankBetween() {
        // gold (50) is faster than stone (100); something between them in stats lands above both "weaker" ranks
        int rank = UpgradeMath.rankAmong(VANILLA, StatKey.of(0, -30, 1, 13, 40));
        assertTrue(rank > 50 && rank < 100, "rank " + rank);
    }
}
