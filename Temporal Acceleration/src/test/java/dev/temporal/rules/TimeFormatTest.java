package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimeFormatTest {
    @Test void displaysOnlyHumanReadableUnits() {
        assertEquals("0 s", TimeFormat.format(0));
        assertEquals("0 s", TimeFormat.format(19));
        assertEquals("1 s", TimeFormat.format(20));
        assertEquals("59 s", TimeFormat.format(1199));
        assertEquals("1 min", TimeFormat.format(1200));
        assertEquals("1 min 1 s", TimeFormat.format(1220));
        assertEquals("1 h", TimeFormat.format(72000));
        assertEquals("1 h 1 s", TimeFormat.format(72020));
        assertEquals("1 h 2 min 3 s", TimeFormat.format((3600 + 120 + 3) * 20));
    }

    @Test void supportsTheFullReservoirRangeWithoutDaysOrOverflow() {
        assertEquals("720 h", TimeFormat.format(51_840_000));
        assertEquals("29826 h 9 min 42 s", TimeFormat.format(Integer.MAX_VALUE));
        assertEquals("0 s", TimeFormat.format(-1));
    }
}
