package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimeAccountTest {
    private static void seconds(TimeAccount account, int seconds, boolean carrying) {
        for (int tick = 0; tick < seconds * 20; tick++) {
            account.tick(carrying, 20, 1000);
        }
    }

    @Test void oneGainPerTwentyEligiblePlayerTicks() {
        TimeAccount account = new TimeAccount(0);
        for (int tick = 0; tick < 19; tick++) {
            account.tick(true, 20, 1000);
        }
        assertEquals(0, account.stored());
        account.tick(true, 20, 1000);
        assertEquals(20, account.stored());
        seconds(account, 4, true);
        assertEquals(100, account.stored());
    }

    @Test void noItemMeansNoGainButExistingBalanceIsKept() {
        TimeAccount account = new TimeAccount(80);
        seconds(account, 100, false);
        assertEquals(80, account.stored());
        seconds(account, 1, true);
        assertEquals(100, account.stored());
    }

    @Test void partialSecondsCannotBeFarmedByRemovingAndReequippingItem() {
        TimeAccount account = new TimeAccount(0);
        for (int tick = 0; tick < 19; tick++) {
            account.tick(true, 20, 1000);
        }
        account.tick(false, 20, 1000);
        account.tick(true, 20, 1000);
        assertEquals(0, account.stored());
        for (int tick = 0; tick < 19; tick++) {
            account.tick(true, 20, 1000);
        }
        assertEquals(20, account.stored());
    }

    @Test void allTargetsSpendTheSameAccountWithoutOverdraft() {
        TimeAccount account = new TimeAccount(100);
        account.spend(40);
        assertEquals(60, account.stored());
        account.spend(50);
        assertEquals(10, account.stored());
        account.spend(100);
        assertEquals(0, account.stored());
    }

    @Test void charactersAreIndependentEvenWhenTheyExchangeItems() {
        TimeAccount alice = new TimeAccount(200);
        TimeAccount bob = new TimeAccount(40);
        // Ownership of an item is absent from balances; only the new holder starts accruing.
        seconds(alice, 1, false);
        seconds(bob, 1, true);
        assertEquals(200, alice.stored());
        assertEquals(60, bob.stored());
        bob.spend(10);
        assertEquals(200, alice.stored());
        assertEquals(50, bob.stored());
    }

    @Test void capacityAndOverflowAreClampedIncludingWhenNoItemIsCarried() {
        TimeAccount account = new TimeAccount(Integer.MAX_VALUE);
        seconds(account, 1, true);
        assertEquals(1000, account.stored());
        account.tick(false, 0, 50);
        assertEquals(50, account.stored());
        assertEquals(0, new TimeAccount(-1).stored());
    }

    @Test void balanceSyncIsBatchedAndDoesNotRepeatWithoutChanges() {
        TimeAccount account = new TimeAccount(100);
        assertTrue(account.takeDirty());
        assertFalse(account.takeDirty());
        account.spend(10);
        account.spend(20);
        assertEquals(70, account.stored());
        assertTrue(account.takeDirty());
        assertFalse(account.takeDirty());
        account.tick(false, 20, 1000);
        account.spend(0);
        assertFalse(account.takeDirty());
        seconds(account, 1, true);
        assertTrue(account.takeDirty());
        assertFalse(account.takeDirty());
    }

    @Test void reloadingPersistedBalanceDoesNotCreditOfflineTimeOrCopyPartialSeconds() {
        TimeAccount before = new TimeAccount(100);
        for (int tick = 0; tick < 19; tick++) {
            before.tick(true, 20, 1000);
        }
        TimeAccount reloaded = new TimeAccount(before.stored());
        reloaded.tick(true, 20, 1000);
        assertEquals(100, reloaded.stored());
        reloaded.spend(20);
        assertEquals(100, before.stored());
    }
}
