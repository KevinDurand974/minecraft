package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ClockPaymentTest {
    private static final int CAPACITY = 100_000;

    @Test void creativeClockWorksAtZeroWithoutTouchingTheAccount() {
        var account = new TimeAccount(0);
        var free = new ClockPayment(new TimedAcceleration(1024, 100, 600), true);
        assertTrue(free.replace(account, null, 100, CAPACITY));
        assertEquals(0, account.stored());
        assertEquals(0, free.refund(101));
    }

    @Test void unlimitedActivationsNeverCreateRefundableTime() {
        var account = new TimeAccount(250);
        ClockPayment previous = null;
        for (int i = 0; i < 1000; i++) {
            var next = new ClockPayment(new TimedAcceleration(2, i, 600), true);
            assertTrue(next.replace(account, previous, i, CAPACITY));
            previous = next;
        }
        assertEquals(250, account.stored());
        assertEquals(0, previous.refund(999));
    }

    @Test void switchingToCreativeRefundsOnlyPreviouslyPaidRemainder() {
        var account = new TimeAccount(1200);
        var paid = new ClockPayment(new TimedAcceleration(2, 100, 600), false);
        assertTrue(paid.replace(account, null, 100, CAPACITY));
        var free = new ClockPayment(new TimedAcceleration(4, 200, 600), true);
        assertTrue(free.replace(account, paid, 200, CAPACITY));
        assertEquals(1000, account.stored());
        assertEquals(0, free.refund(200));
    }

    @Test void switchingToNormalCannotSpendOrRefundFreeTime() {
        var account = new TimeAccount(0);
        var free = new ClockPayment(new TimedAcceleration(2, 100, 600), true);
        var paid = new ClockPayment(new TimedAcceleration(4, 200, 600), false);
        assertFalse(paid.replace(account, free, 200, CAPACITY));
        assertEquals(0, account.stored());
        account.refund(3000, CAPACITY);
        assertTrue(paid.replace(account, free, 200, CAPACITY));
        assertEquals(600, account.stored());
    }
}
