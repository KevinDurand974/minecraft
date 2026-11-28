package dev.temporal.content;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.temporal.rules.TimeAccount;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimeAccountCodecTest {
    private static TimeAccount read(String json) {
        return TimeAccountCodec.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    private static TimeAccount copy(TimeAccount account) {
        var json = TimeAccountCodec.CODEC.codec().encodeStart(JsonOps.INSTANCE, account).getOrThrow();
        return TimeAccountCodec.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    @Test void legacyAccountWithoutMarkerReceivesOnlyOneMinimumTopUp() {
        TimeAccount account = read("{\"ticks\":200}");
        assertFalse(account.initialCreditApplied());
        account.initialize(1200, 10000);
        assertEquals(1200, account.stored());
        account.replacePayment(0, 1200, 10000);
        TimeAccount reloaded = copy(account);
        assertTrue(reloaded.initialCreditApplied());
        reloaded.initialize(1200, 10000);
        assertEquals(0, reloaded.stored());
    }

    @Test void copyOnDeathSerializationPreservesTheSpentInitialCreditMarker() {
        TimeAccount old = new TimeAccount(0);
        old.initialize(2400, 10000);
        old.replacePayment(0, 1200, 10000);
        TimeAccount next = copy(old);
        next.initialize(2400, 10000);
        assertEquals(1200, next.stored());
        assertTrue(next.initialCreditApplied());
        next.replacePayment(0, 1200, 10000);
        assertEquals(1200, old.stored());
    }

    @Test void defaultZeroInitializationIsNotLostAcrossSaveReload() {
        TimeAccount account = new TimeAccount(0);
        account.initialize(0, 10000);
        TimeAccount reloaded = copy(account);
        assertTrue(reloaded.initialCreditApplied());
        reloaded.initialize(1200, 10000);
        assertEquals(0, reloaded.stored());
    }

    @Test void fullIntegerRangePersistsAndNegativeBalanceIsRejected() {
        assertEquals(Integer.MAX_VALUE, copy(new TimeAccount(Integer.MAX_VALUE, true)).stored());
        assertTrue(TimeAccountCodec.CODEC.codec().parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"ticks\":-1}")).error().isPresent());
    }
}
