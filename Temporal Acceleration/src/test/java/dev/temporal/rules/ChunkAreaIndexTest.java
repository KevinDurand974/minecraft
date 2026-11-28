package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChunkAreaIndexTest {
    private static <T> List<T> list(Iterable<T> values) {
        var result = new ArrayList<T>();
        values.forEach(result::add);
        return result;
    }

    @Test void maximumRadiusIndexesAllChunksAcrossPositiveAndNegativeBorders() {
        for (int x : new int[] {-32, -17, -1, 0, 1, 15, 16, 31}) {
            var index = new ChunkAreaIndex<String>();
            index.add(x, -x, 16, "protector");
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++)
                    assertEquals(List.of("protector"), list(index.candidates(x + dx, -x + dz)));
            }
            assertTrue(list(index.candidates(x + 64, -x)).isEmpty());
        }
    }

    @Test void hostShieldHasNoDuplicateReferencesAndClearRemovesEverySource() {
        var index = new ChunkAreaIndex<String>();
        index.add(-1, -1, 0, "shield");
        index.add(0, 0, 16, "protector");
        assertEquals(List.of("shield", "protector"), list(index.candidates(-1, -1)));
        assertEquals(List.of("protector"), list(index.candidates(0, 0)));
        index.clear();
        assertTrue(list(index.candidates(-1, -1)).isEmpty());
        assertTrue(list(index.candidates(0, 0)).isEmpty());
    }

    @Test void invalidRadiiAreRejectedAndCoordinateArithmeticDoesNotOverflow() {
        var index = new ChunkAreaIndex<String>();
        assertThrows(IllegalArgumentException.class, () -> index.add(0, 0, -1, "bad"));
        assertThrows(IllegalArgumentException.class, () -> index.add(0, 0, 17, "bad"));
        index.add(Integer.MIN_VALUE, Integer.MAX_VALUE, 16, "edge");
        assertEquals(List.of("edge"), list(index.candidates(Integer.MIN_VALUE, Integer.MAX_VALUE)));
    }
}
