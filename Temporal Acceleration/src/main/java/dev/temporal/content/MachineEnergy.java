package dev.temporal.content;

import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Shared transactional, per-world-tick limits across all faces and all callers. */
public final class MachineEnergy extends SnapshotJournal<MachineEnergy.State> implements EnergyHandler {
    private final int capacity;
    private final IntSupplier input, output;
    private final LongSupplier clock;
    private final Runnable changed;
    private int stored, inserted, extracted;
    private long tick = Long.MIN_VALUE;
    record State(int stored, int inserted, int extracted, long tick) {}

    public MachineEnergy(int capacity, IntSupplier input, IntSupplier output, LongSupplier clock, Runnable changed) {
        this.capacity = capacity; this.input = input; this.output = output; this.clock = clock; this.changed = changed;
    }
    @Override public long getAmountAsLong() { return stored; }
    @Override public long getCapacityAsLong() { return capacity; }
    public int stored() { return stored; }
    public void load(int value) { stored = Math.clamp(value, 0, capacity); inserted = extracted = 0; tick = Long.MIN_VALUE; }
    private void rollover() { if (tick != clock.getAsLong()) { tick = clock.getAsLong(); inserted = extracted = 0; } }
    @Override public int insert(int amount, TransactionContext transaction) {
        if (amount < 0) throw new IllegalArgumentException("Negative energy transfer");
        int used = tick == clock.getAsLong() ? inserted : 0;
        int moved = Math.min(amount, Math.min(capacity - stored, Math.max(0, input.getAsInt() - used)));
        if (moved > 0) { updateSnapshots(transaction); rollover(); stored += moved; inserted += moved; }
        return moved;
    }
    @Override public int extract(int amount, TransactionContext transaction) {
        if (amount < 0) throw new IllegalArgumentException("Negative energy transfer");
        int used = tick == clock.getAsLong() ? extracted : 0;
        int moved = Math.min(amount, Math.min(stored, Math.max(0, output.getAsInt() - used)));
        if (moved > 0) { updateSnapshots(transaction); rollover(); stored -= moved; extracted += moved; }
        return moved;
    }
    public boolean spend(int amount) {
        if (amount < 0 || stored < amount) return false;
        if (amount > 0) { stored -= amount; changed.run(); }
        return true;
    }
    public boolean generate(int amount) {
        if (amount <= 0 || amount > capacity - stored) return false;
        stored += amount; changed.run(); return true;
    }
    @Override protected State createSnapshot() { return new State(stored, inserted, extracted, tick); }
    @Override protected void revertToSnapshot(State state) { stored = state.stored; inserted = state.inserted; extracted = state.extracted; tick = state.tick; }
    @Override protected void onRootCommit(State originalState) { if (stored != originalState.stored) changed.run(); }
}
