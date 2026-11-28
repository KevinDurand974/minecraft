package dev.temporal.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimedAccelerationTest {
    private static TimedAcceleration effect(int multiplier, long start) {
        return new TimedAcceleration(multiplier, start, TimedAcceleration.DEFAULT_DURATION_TICKS);
    }

    @Test void thirtySecondsTimesTotalMultiplierIsPrepaid() {
        assertEquals(1200, effect(2, 0).cost()); // 60 stored seconds, not 30 extra seconds.
        assertEquals(153600, effect(256, 0).cost());
        assertEquals(614400, effect(1024, 0).cost());
    }

    @Test void durationExpiresExactlyOnceAtThirtySeconds() {
        TimedAcceleration effect = effect(4, 100);
        assertEquals(600, effect.remainingTicks(100));
        assertEquals(1, effect.remainingTicks(699));
        assertEquals(0, effect.remainingTicks(700));
        assertEquals(0, effect.refundableTicks(701));
    }

    @Test void clockRewindCannotRefundMoreThanTheOriginalPayment() {
        assertEquals(2400, effect(4, 500).refundableTicks(0));
    }

    @Test void changingSpeedAfterTenSecondsCreditsOnlyTwentyUnusedSeconds() {
        TimeAccount account = new TimeAccount(6000);
        TimedAcceleration old = effect(2, 0);
        assertTrue(account.replacePayment(0, old.cost(), 10000));
        assertEquals(4800, account.stored());
        TimedAcceleration next = effect(4, 200);
        assertEquals(800, old.refundableTicks(200));
        assertTrue(account.replacePayment(old.refundableTicks(200), next.cost(), 10000));
        assertEquals(3200, account.stored()); // 1600 additional ticks, not the full 2400 again.
        assertEquals(600, next.remainingTicks(200));
    }

    @Test void repeatedChangesCannotRefundTimeAlreadyConsumed() {
        TimeAccount account = new TimeAccount(10000);
        TimedAcceleration first = effect(2, 0);
        account.replacePayment(0, first.cost(), 10000);
        TimedAcceleration second = effect(4, 200);
        account.replacePayment(first.refundableTicks(200), second.cost(), 10000);
        TimedAcceleration third = effect(8, 300);
        account.replacePayment(second.refundableTicks(300), third.cost(), 10000);
        assertEquals(10000 - 400 - 400 - third.cost(), account.stored());
    }

    @Test void negativeDifferenceRefundsTheBalance() {
        TimeAccount account = new TimeAccount(1000);
        assertTrue(account.replacePayment(effect(8, 0).refundableTicks(200), effect(2, 200).cost(), 10000));
        assertEquals(3000, account.stored()); // 3200 credit - 1200 new price.
    }

    @Test void failedUpgradePreservesTheAccountAndCanLeaveTheOldEffectRunning() {
        TimeAccount account = new TimeAccount(100);
        account.takeDirty();
        TimedAcceleration old = effect(2, 0);
        assertFalse(account.replacePayment(old.refundableTicks(200), effect(4, 200).cost(), 10000));
        assertEquals(100, account.stored());
        assertFalse(account.takeDirty());
        assertEquals(400, old.remainingTicks(200));
    }

    @Test void exactPaymentMayEmptyTheAccountWithoutDebt() {
        TimeAccount account = new TimeAccount(1200);
        assertTrue(account.replacePayment(0, effect(2, 0).cost(), 10000));
        assertEquals(0, account.stored());
    }

    @Test void earlyCleanupRefundsOnlyUnusedTimeAndHonorsCapacity() {
        TimeAccount account = new TimeAccount(100);
        account.refund(effect(4, 0).refundableTicks(500), 10000);
        assertEquals(500, account.stored());
        account.refund(1000, 800);
        assertEquals(800, account.stored());
    }

    @Test void refundComparisonDoesNotOverflowSignedIntegerBalance() {
        TimeAccount account = new TimeAccount(Integer.MAX_VALUE);
        assertTrue(account.replacePayment(614400, 1200, Integer.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE, account.stored());
    }

    @Test void configurableDurationAndOutstandingPriceAreCapturedAtActivation() {
        TimedAcceleration old = new TimedAcceleration(4, 0, 1200);
        TimedAcceleration next = new TimedAcceleration(8, 200, 600);
        assertEquals(4000, old.refundableTicks(200));
        assertEquals(4800, next.cost());
        assertEquals(73_728_000, new TimedAcceleration(1024, 0, 72000).cost());
    }

    @Test void invalidPaymentsAndEffectsAreRejected() {
        TimeAccount account = new TimeAccount(0);
        assertThrows(IllegalArgumentException.class, () -> account.replacePayment(-1, 0, 1000));
        assertThrows(IllegalArgumentException.class, () -> account.replacePayment(0, -1, 1000));
        assertThrows(IllegalArgumentException.class, () -> new TimedAcceleration(1, 0, 600));
        assertThrows(IllegalArgumentException.class, () -> new TimedAcceleration(2048, 0, 600));
        assertThrows(IllegalArgumentException.class, () -> new TimedAcceleration(2, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new TimedAcceleration(2, 0, 72001));
    }
}
