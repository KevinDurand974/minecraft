package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LinkAreaTest {
    @Test void inclusiveLimitAllowsThinRectanglesAndFlatSquares() {
        assertEquals(1, new LinkArea(0, 0, 0, 0, 0, 0).volume());
        assertTrue(new LinkArea(0, 0, 0, 8, 0, 0).valid());
        assertTrue(new LinkArea(0, 0, 0, 2, 2, 0).valid());
        assertTrue(new LinkArea(0, 0, 0, 9, 0, 0).valid());
        assertTrue(new LinkArea(0, 0, 0, 17, 0, 0).valid());
        assertTrue(new LinkArea(0, 0, 0, 2, 2, 1).valid());
        assertFalse(new LinkArea(0, 0, 0, 18, 0, 0).valid());
        assertFalse(new LinkArea(0, 0, 0, 2, 2, 2).valid());
    }
    @Test void reversedNegativeCornersAndVerticalSelectionsWork() {
        var a = new LinkArea(-1, -10, 5, -1, -18, 5);
        assertEquals(9, a.volume()); assertTrue(a.valid());
        assertEquals(-18, a.minY()); assertEquals(-10, a.maxY());
    }
    @Test void bothEndpointsMustFitControllerCube() {
        assertTrue(new LinkArea(8, 16, 16, 16, 16, 16).inRange(0, 0, 0));
        assertFalse(new LinkArea(9, 0, 0, 17, 0, 0).inRange(0, 0, 0));
        assertFalse(new LinkArea(-17, 0, 0, -9, 0, 0).inRange(0, 0, 0));
    }
    @Test void upgradedRangeChecksBothCornersAndNotOnlyTheFirst() {
        assertTrue(new LinkArea(40, 0, 0, 48, 0, 0).inRange(0, 0, 0, 48));
        assertFalse(new LinkArea(41, 0, 0, 49, 0, 0).inRange(0, 0, 0, 48));
        assertFalse(new LinkArea(17, 0, 0, 18, 0, 0).inRange(0, 0, 0));
    }
    @Test void hostileCoordinatesCannotOverflowIntoAcceptedOrEnumeratedArea() {
        var a = new LinkArea(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, a.volume()); assertFalse(a.valid());
        assertFalse(new LinkArea(0, 0, 0, Integer.MAX_VALUE, 0, 0).valid());
    }
}
