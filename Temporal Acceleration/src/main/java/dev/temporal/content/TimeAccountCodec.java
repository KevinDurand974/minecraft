package dev.temporal.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.temporal.rules.TimeAccount;

/** Persists the one-time credit marker across saves and copyOnDeath attachment cloning. */
public final class TimeAccountCodec {
    public static final MapCodec<TimeAccount> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("ticks").forGetter(TimeAccount::stored),
            Codec.BOOL.optionalFieldOf("initial_credit_applied", false).forGetter(TimeAccount::initialCreditApplied)
    ).apply(instance, TimeAccount::new));

    private TimeAccountCodec() {}
}
