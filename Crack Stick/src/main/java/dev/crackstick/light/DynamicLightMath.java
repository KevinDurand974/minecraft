package dev.crackstick.light;

import dev.crackstick.CrackStick;

/** Pure light falloff, shared by the dynamic light engine and the tests. */
public final class DynamicLightMath {
    private DynamicLightMath() {}

    /**
     * Light received by a block at offset (dx, dy, dz) from the block holding a source:
     * the source level minus the straight-line distance, rounded, never negative.
     */
    public static int levelAt(int dx, int dy, int dz) {
        int squared = dx * dx + dy * dy + dz * dz;
        int reach = CrackStick.LIGHT_LEVEL;
        if (squared >= reach * reach) return 0;
        return Math.max(0, (int) (reach + 0.5 - Math.sqrt(squared)));
    }
}
