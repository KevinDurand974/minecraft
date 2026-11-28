package dev.temporal.rules;

/** Non-negative signed-32-bit storage math; intermediate additions must never wrap. */
public final class StoredTime {
    private StoredTime() {}

    public static int clamp(int stored, int capacity) {
        return Math.clamp(stored, 0, Math.max(0, capacity));
    }

    public static int accumulate(int stored, int gained, int capacity) {
        return (int) Math.min((long) clamp(stored, capacity) + Math.max(0, gained), Math.max(0, capacity));
    }

    public static int spend(int stored, int executedExtraTicks) {
        return (int) Math.max(0L, (long) Math.max(0, stored) - Math.max(0, executedExtraTicks));
    }

    public static int paidCalls(int desiredCalls, int freeCalls, int available) {
        return Math.min(Math.max(0, desiredCalls - freeCalls), Math.max(0, available));
    }
}
