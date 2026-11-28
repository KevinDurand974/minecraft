package dev.temporal.rules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Broad-phase index: radius 16 adds at most nine chunk references, never 35,937 positions. */
public final class ChunkAreaIndex<T> {
    private final Map<Long, List<T>> chunks = new HashMap<>();

    public void clear() { chunks.clear(); }

    public void add(int x, int z, int radius, T source) {
        if (radius < 0 || radius > AccelerationLimits.MAX_BLOCK_RADIUS)
            throw new IllegalArgumentException("Invalid horizontal radius: " + radius);
        int minX = (int) (((long) x - radius) >> 4);
        int maxX = (int) (((long) x + radius) >> 4);
        int minZ = (int) (((long) z - radius) >> 4);
        int maxZ = (int) (((long) z + radius) >> 4);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                chunks.computeIfAbsent(key(cx, cz), ignored -> new ArrayList<>(1)).add(source);
            }
        }
    }

    /** Candidates only: callers must check exact horizontal/vertical bounds and live host identity. */
    public Iterable<T> candidates(int x, int z) {
        return chunks.getOrDefault(key(x >> 4, z >> 4), List.of());
    }

    private static long key(int x, int z) {
        return (x & 0xFFFFFFFFL) | ((z & 0xFFFFFFFFL) << 32);
    }
}
