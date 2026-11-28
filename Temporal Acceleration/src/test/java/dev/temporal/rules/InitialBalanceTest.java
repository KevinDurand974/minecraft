package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InitialBalanceTest {
    @Test void defaultZeroIsStillRecordedAsInitialized() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(0, 10000);
        assertEquals(0, account.stored());
        assertTrue(account.initialCreditApplied());
        account.initialize(1200, 10000);
        assertEquals(0, account.stored());
    }

    @Test void newCharacterReceivesConfiguredStartingTimeOnlyOnce() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(2400, 10000);
        assertEquals(2400, account.stored());
        assertTrue(account.replacePayment(0, 1200, 10000));
        account.initialize(2400, 10000);
        assertEquals(1200, account.stored());
    }

    @Test void freelySpendableToZeroAndReconnectDoesNotRefill() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(1200, 10000);
        assertTrue(account.replacePayment(0, 1200, 10000));
        assertEquals(0, account.stored());
        account.takeDirty();
        account.initialize(1200, 10000);
        assertEquals(0, account.stored());
        assertFalse(account.takeDirty());
    }

    @Test void unmarkedExistingBalanceIsToppedUpNotAddedTo() {
        TimeAccount low = new TimeAccount(1000);
        low.initialize(1200, 10000);
        assertEquals(1200, low.stored());
        TimeAccount high = new TimeAccount(5000);
        high.initialize(1200, 10000);
        assertEquals(5000, high.stored());
    }

    @Test void startingBalanceCannotExceedCapacityOrOverflow() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(Integer.MAX_VALUE, 10000);
        assertEquals(10000, account.stored());
        TimeAccount full = new TimeAccount(0);
        full.initialize(Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, full.stored());
    }

    @Test void restoredMarkerPreventsCreditAfterReloadDeathOrItemExchange() {
        TimeAccount restored = new TimeAccount(400, true);
        restored.initialize(1200, 10000);
        assertEquals(400, restored.stored());
        TimeAccount cloned = new TimeAccount(restored.stored(), restored.initialCreditApplied());
        cloned.initialize(10000, 10000);
        assertEquals(400, cloned.stored());
    }

    @Test void initializationDoesNotRequireAccumulationOrAnItem() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(1200, 10000);
        for (int i = 0; i < 100; i++) account.tick(false, 0, 10000);
        assertEquals(1200, account.stored());
    }

    @Test void zeroCreditStillMarksPersistenceDirtyExactlyOnce() {
        TimeAccount account = new TimeAccount(0);
        account.takeDirty();
        account.initialize(0, 10000);
        assertTrue(account.takeDirty());
        account.initialize(0, 10000);
        assertFalse(account.takeDirty());
    }
}
