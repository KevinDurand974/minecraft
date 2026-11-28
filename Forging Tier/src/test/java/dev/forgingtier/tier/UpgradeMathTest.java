package dev.forgingtier.tier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.forgingtier.tier.UpgradeMath.Anchor;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpgradeMathTest {
    // Vanilla pickaxe durabilities with the ranks shipped in the default tier files.
    private static final List<Anchor> VANILLA = List.of(
            new Anchor(0, 59),      // wood
            new Anchor(50, 32),     // gold (weaker than wood: ignored as an anchor)
            new Anchor(100, 131),   // stone
            new Anchor(200, 190),   // copper
            new Anchor(300, 250),   // iron
            new Anchor(400, 1561),  // diamond
            new Anchor(500, 2031)); // netherite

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
    void defaultXpCostIsClamped() {
        assertEquals(1, UpgradeMath.defaultXpCost(0));
        assertEquals(10, UpgradeMath.defaultXpCost(400));
        assertEquals(39, UpgradeMath.defaultXpCost(100_000));
    }

    @Test
    void bronzeLikeMaterialLandsBetweenCopperAndIron() {
        int rank = UpgradeMath.interpolateRank(VANILLA, 220);
        assertTrue(rank > 200 && rank < 300, "rank " + rank);
    }

    @Test
    void equalDurabilityGetsSameRank() {
        assertEquals(300, UpgradeMath.interpolateRank(VANILLA, 250));
    }

    @Test
    void strongerThanNetheriteGoesAbove() {
        assertEquals(550, UpgradeMath.interpolateRank(VANILLA, 3000));
    }

    @Test
    void weakerThanWoodGoesBelow() {
        assertEquals(-50, UpgradeMath.interpolateRank(VANILLA, 20));
    }
}
