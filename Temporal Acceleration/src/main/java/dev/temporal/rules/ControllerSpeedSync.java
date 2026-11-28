package dev.temporal.rules;

/** One slot's optimistic speed, independent of widget focus and delayed menu synchronization. */
public final class ControllerSpeedSync {
    private int value;
    private int sequence;
    private boolean dirty;
    private boolean pending;

    public ControllerSpeedSync(int initial) { value = initial; }
    public int value() { return value; }
    public boolean dirty() { return dirty; }
    public boolean pending() { return pending; }
    public void edit(int requested) { value = requested; dirty = true; }
    public int sent() { dirty = false; pending = true; return ++sequence; }
    public void sync(int authoritative) {
        if (!dirty && !pending) value = authoritative;
    }
    public boolean acknowledge(int revision, int authoritative) {
        if (!pending || revision != sequence) return false;
        pending = false;
        if (!dirty) value = authoritative;
        return true;
    }
    public void reset(int authoritative) {
        value = authoritative;
        dirty = false;
        pending = false;
    }
}
