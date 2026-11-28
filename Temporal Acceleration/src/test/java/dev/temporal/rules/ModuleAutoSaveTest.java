package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ModuleAutoSaveTest {
    private ModuleAutoSave editor() { return new ModuleAutoSave(1, 0, 100, 2, 3, 1800); }

    @Test void unchangedAndReinitializedValuesNeverSend() {
        var save = editor();
        save.changed(1, 0, 100);
        for (int i = 0; i < 10; i++) assertTrue(save.tick().isEmpty());
        assertTrue(save.flush().isEmpty());
    }

    @Test void editsAreCoalescedAndDoNotRepeat() {
        var save = editor();
        save.changed(2, 1, 200);
        for (int i = 0; i < 3; i++) assertTrue(save.tick().isEmpty());
        save.changed(2, 3, 1800);
        for (int i = 0; i < 3; i++) assertTrue(save.tick().isEmpty());
        assertEquals(new ModuleAutoSave.Values(2, 3, 1800), save.tick().orElseThrow());
        assertTrue(save.tick().isEmpty());
        assertTrue(save.flush().isEmpty());
    }

    @Test void closingFlushesImmediatelyAndOnlyOnce() {
        var save = editor();
        save.changed(0, 0, 100);
        assertEquals(new ModuleAutoSave.Values(0, 0, 100), save.flush().orElseThrow());
        assertTrue(save.flush().isEmpty());
        for (int i = 0; i < 5; i++) assertTrue(save.tick().isEmpty());
    }

    @Test void invalidAndPartialTextNeverReplacesLastValidValues() {
        var save = editor();
        for (int[] value : new int[][] {{-1, 0, 100}, {3, 0, 100}, {1, -1, 100}, {1, 4, 100},
                {1, 0, -1}, {1, 0, 0}, {1, 0, 99}, {1, 0, 1801}}) save.changed(value[0], value[1], value[2]);
        assertTrue(save.flush().isEmpty());
        save.changed(2, 3, 400);
        save.changed(2, -1, 400);
        assertEquals(new ModuleAutoSave.Values(2, 3, 400), save.flush().orElseThrow());
    }

    @Test void returningToSavedValuesCancelsPendingSend() {
        var save = editor();
        save.changed(2, 3, 400);
        save.changed(1, 0, 100);
        for (int i = 0; i < 5; i++) assertTrue(save.tick().isEmpty());
        assertTrue(save.flush().isEmpty());
    }

    @Test void protectionRadiusChangesRetainHiddenZeroSpeed() {
        var save = new ModuleAutoSave(1, 1, 0, 16, 16, 0, 0);
        save.changed(2, 3, 0);
        assertEquals(new ModuleAutoSave.Values(2, 3, 0), save.flush().orElseThrow());
    }

    @Test void exactTypedPercentagesAreNotQuantizedByAutosave() {
        var save = editor();
        save.changed(1, 0, 150);
        assertEquals(150, save.flush().orElseThrow().speedPercent());
    }

    @Test void changingOnlyVerticalRadiusIsSavedIndependently() {
        var save = editor();
        save.changed(1, 3, 100);
        assertEquals(new ModuleAutoSave.Values(1, 3, 100), save.flush().orElseThrow());
        save.changed(0, 3, 100);
        assertEquals(new ModuleAutoSave.Values(0, 3, 100), save.flush().orElseThrow());
    }
}
