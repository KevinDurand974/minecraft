package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class ControllerSlotUiTest {
    @Test void rightClickAndShiftLeftSelectButPlainLeftRemainsNative() {
        assertFalse(ControllerSlotUi.selects(0, false));
        assertTrue(ControllerSlotUi.selects(0, true));
        assertTrue(ControllerSlotUi.selects(1, false));
        assertTrue(ControllerSlotUi.selects(1, true));
        assertFalse(ControllerSlotUi.selects(2, false));
        assertFalse(ControllerSlotUi.selects(2, true));
        assertFalse(ControllerSlotUi.selects(-1, false));
    }
    @Test void eachStatusHasAnOpaqueColorAndADistinctAsciiIcon() {
        var colors = new HashSet<Integer>();
        var icons = new HashSet<String>();
        for (int status = 0; status <= 5; status++) {
            var indicator = ControllerSlotUi.indicator(status);
            assertEquals(255, indicator.color() >>> 24);
            assertTrue(colors.add(indicator.color()));
            assertTrue(icons.add(indicator.icon()));
            assertEquals(1, indicator.icon().length());
            assertTrue(indicator.icon().charAt(0) < 128);
        }
    }
    @Test void onlyControlRightClickIdentifiesRatherThanEditingOrMovingItems() {
        assertTrue(ControllerSlotUi.identifies(1, true));
        assertFalse(ControllerSlotUi.identifies(1, false));
        assertFalse(ControllerSlotUi.identifies(0, true));
        assertFalse(ControllerSlotUi.identifies(2, true));
    }
    @Test void controlWheelChangesSlotsInBothDirectionsAndWraps() {
        assertEquals(3, ControllerSlotUi.scrolledSlot(4, 1));
        assertEquals(5, ControllerSlotUi.scrolledSlot(4, -1));
        assertEquals(8, ControllerSlotUi.scrolledSlot(0, .1));
        assertEquals(0, ControllerSlotUi.scrolledSlot(8, -.1));
        assertEquals(4, ControllerSlotUi.scrolledSlot(4, 0));
        assertEquals(4, ControllerSlotUi.scrolledSlot(4, Double.NaN));
        assertEquals(4, ControllerSlotUi.scrolledSlot(4, Double.POSITIVE_INFINITY));
    }
    @Test void wheelUsesTheInstalledExpansionCapacity() {
        assertEquals(17, ControllerSlotUi.scrolledSlot(0, 1, 18));
        assertEquals(0, ControllerSlotUi.scrolledSlot(17, -1, 18));
        assertEquals(26, ControllerSlotUi.scrolledSlot(0, 1, 27));
        assertEquals(0, ControllerSlotUi.scrolledSlot(26, -1, 27));
    }
    @Test void unknownStatusesUseTheNeutralIndicator() {
        assertEquals(ControllerSlotUi.indicator(0), ControllerSlotUi.indicator(-1));
        assertEquals(ControllerSlotUi.indicator(0), ControllerSlotUi.indicator(6));
    }
}
