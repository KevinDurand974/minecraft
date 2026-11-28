package dev.temporal.rules;

/** Per-character account: balance and initial-credit marker persist; only the balance is sent to its owner. */
public final class TimeAccount {
    private int stored;
    private int eligibleTicks;
    private boolean initialCreditApplied;
    private boolean dirty = true;

    public TimeAccount(int stored) {
        this(stored, false);
    }

    public TimeAccount(int stored, boolean initialCreditApplied) {
        this.stored = Math.max(0, stored);
        this.initialCreditApplied = initialCreditApplied;
    }

    public boolean initialCreditApplied() {
        return initialCreditApplied;
    }

    /** First world entry only: top up to the configured starting balance, never add it repeatedly. */
    public void initialize(int initialTicks, int capacity) {
        if (!initialCreditApplied) {
            initialCreditApplied = true;
            dirty = true; // Persist the marker even when the configured initial credit is zero.
            update(StoredTime.clamp(Math.max(stored, initialTicks), capacity));
        }
    }

    public int stored() {
        return stored;
    }

    /** Called once per player tick, never once per item. */
    public void tick(boolean eligible, int gainPerSecond, int capacity) {
        update(StoredTime.clamp(stored, capacity));
        if (!eligible) {
            eligibleTicks = 0;
        } else if (++eligibleTicks == 20) {
            eligibleTicks = 0;
            update(StoredTime.accumulate(stored, gainPerSecond, capacity));
        }
    }

    public void spend(int actualExtraTicks) {
        update(StoredTime.spend(stored, actualExtraTicks));
    }

    /** Atomic comparison: unsuccessful upgrades leave both the account and existing effect untouched. */
    public boolean replacePayment(int refundableTicks, int newCost, int capacity) {
        if (refundableTicks < 0 || newCost < 0) {
            throw new IllegalArgumentException("Negative payment");
        }
        long available = (long) stored + refundableTicks;
        if (available < newCost) {
            return false;
        }
        update((int) Math.min(Math.max(0, capacity), available - newCost));
        return true;
    }

    public void refund(int ticks, int capacity) {
        replacePayment(ticks, 0, capacity);
    }

    private void update(int value) {
        if (stored != value) {
            stored = value;
            dirty = true;
        }
    }

    public boolean takeDirty() {
        boolean result = dirty;
        dirty = false;
        return result;
    }
}
