package dev.friendlylibrary.rules;

/** Pure points math: a level N book is worth 2^(N-1) points. */
public final class EnchantPoints {
    public static final int MAX_LEVEL_CAP = 63;

    private EnchantPoints() {
    }

    public static long points(int level) {
        if (level < 1) {
            return 0;
        }
        if (level > MAX_LEVEL_CAP) {
            throw new IllegalArgumentException("level above cap: " + level);
        }
        return 1L << (level - 1);
    }

    public static long addSaturating(long a, long b) {
        long sum = a + b;
        if (((a ^ sum) & (b ^ sum)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return sum;
    }

    public static int maxAffordableLevel(long stock, int registeredMax) {
        int top = Math.min(registeredMax, MAX_LEVEL_CAP);
        int best = 0;
        for (int n = 1; n <= top; n++) {
            if (points(n) <= stock) {
                best = n;
            } else {
                break;
            }
        }
        return best;
    }

    public static int repairCost(long totalPoints) {
        if (totalPoints <= 1) {
            return 0;
        }
        int k = 64 - Long.numberOfLeadingZeros(totalPoints - 1);
        if (k >= 31) {
            return Integer.MAX_VALUE;
        }
        return (1 << k) - 1;
    }
}
