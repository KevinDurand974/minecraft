package dev.temporal.rules;

/** Creative time is neither charged nor refundable, even when switching between clock variants. */
public record ClockPayment(TimedAcceleration effect, boolean creative) {
    public int cost() { return creative ? 0 : effect.cost(); }

    public int refund(long now) { return creative ? 0 : effect.refundableTicks(now); }

    public boolean replace(TimeAccount account, ClockPayment previous, long now, int capacity) {
        return account.replacePayment(previous == null ? 0 : previous.refund(now), cost(), capacity);
    }
}
