package dev.temporal.rules;

import java.util.Optional;

/** Coalesces valid editor changes; closing flushes the last valid choice, never invalid text. */
public final class ModuleAutoSave {
    private static final int DELAY_TICKS = 4;
    private final int maxHorizontal;
    private final int maxVertical;
    private final int maxSpeed;
    private final int minSpeed;
    private Values sent;
    private Values pending;
    private int remaining;

    public record Values(int horizontalRadius, int verticalRadius, int speedPercent) {}

    public ModuleAutoSave(int horizontal, int vertical, int speed, int maxHorizontal, int maxVertical, int maxSpeed) {
        this(horizontal, vertical, speed, maxHorizontal, maxVertical, maxSpeed, SpeedControl.MIN);
    }

    public ModuleAutoSave(int horizontal, int vertical, int speed, int maxHorizontal, int maxVertical, int maxSpeed, int minSpeed) {
        this.maxHorizontal = maxHorizontal;
        this.maxVertical = maxVertical;
        this.minSpeed = minSpeed;
        this.maxSpeed = Math.max(minSpeed, maxSpeed);
        sent = pending = new Values(horizontal, vertical, Math.clamp(speed, minSpeed, this.maxSpeed));
    }

    public void changed(int horizontal, int vertical, int speed) {
        if (horizontal < 0 || horizontal > maxHorizontal || vertical < 0 || vertical > maxVertical
                || speed < minSpeed || speed > maxSpeed) return;
        Values next = new Values(horizontal, vertical, speed);
        if (!next.equals(pending)) {
            pending = next;
            remaining = DELAY_TICKS;
        }
    }

    public Optional<Values> tick() {
        if (remaining > 0 && --remaining == 0) return flush();
        return Optional.empty();
    }

    public Optional<Values> flush() {
        remaining = 0;
        if (pending.equals(sent)) return Optional.empty();
        sent = pending;
        return Optional.of(sent);
    }
}
