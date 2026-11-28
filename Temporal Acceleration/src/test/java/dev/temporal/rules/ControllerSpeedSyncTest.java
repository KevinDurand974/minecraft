package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ControllerSpeedSyncTest {
    @Test void oldMenuValueCannotFlashWhileWaitingForAcknowledgement() {
        var state = new ControllerSpeedSync(100);
        state.edit(400);
        int sequence = state.sent();
        for (int frame = 0; frame < 12; frame++) {
            state.sync(100);
            assertEquals(400, state.value(), "Displayed slider must keep the requested speed while the server is behind");
        }
        state.sync(400);
        assertTrue(state.acknowledge(sequence, 400));
        state.sync(400);
        assertEquals(400, state.value());
        assertFalse(state.pending());
    }
    @Test void olderRepliesCannotUndoANewerSliderMoveEvenWhenReturningToTheOriginalSpeed() {
        var state = new ControllerSpeedSync(100);
        state.edit(500);
        int first = state.sent();
        state.edit(100);
        int second = state.sent();
        state.sync(500);
        assertFalse(state.acknowledge(first, 500));
        assertEquals(100, state.value());
        assertTrue(state.acknowledge(second, 100));
        assertEquals(100, state.value());
    }
    @Test void acknowledgementDoesNotOverwriteTextTypedSinceTheLastSend() {
        var state = new ControllerSpeedSync(100);
        state.edit(400);
        int sequence = state.sent();
        state.edit(450);
        assertTrue(state.acknowledge(sequence, 400));
        state.sync(400);
        assertEquals(450, state.value());
        assertTrue(state.dirty());
    }
    @Test void serverRejectionRestoresTheAuthoritativeSpeedAndNormalUpdatesResume() {
        var state = new ControllerSpeedSync(100);
        state.edit(32000);
        int sequence = state.sent();
        assertTrue(state.acknowledge(sequence, 100));
        assertEquals(100, state.value());
        state.sync(600);
        assertEquals(600, state.value());
    }
    @Test void replacingTheLinkDiscardsPendingEditsWithoutReusingARevision() {
        var state = new ControllerSpeedSync(100);
        state.edit(400);
        int old = state.sent();
        state.reset(100);
        assertFalse(state.acknowledge(old, 400));
        state.edit(600);
        int current = state.sent();
        assertNotEquals(old, current);
        assertFalse(state.acknowledge(old, 400));
        assertTrue(state.acknowledge(current, 600));
        assertEquals(600, state.value());
    }
}
