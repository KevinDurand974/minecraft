package dev.crackstick.content;

/** How hard a crack stick is thrown after being charged for some ticks (bow-like curve). */
public final class ThrowPower {
    /** Shorter than this, releasing the click throws nothing. */
    public static final int MIN_CHARGE_TICKS = 3;
    /** Full charge, one second like a bow. */
    public static final int FULL_CHARGE_TICKS = 20;
    public static final float MIN_VELOCITY = 0.25F;
    /** A snowball is thrown at 1.5: a fully charged stick goes about two thirds as far. */
    public static final float MAX_VELOCITY = 1.0F;

    private ThrowPower() {}

    /** Charge from 0 to 1 after {@code ticksHeld} ticks (fractional for smooth animation). */
    public static float charge(float ticksHeld) {
        float charge = Math.clamp(ticksHeld / FULL_CHARGE_TICKS, 0F, 1F);
        return (charge * charge + charge * 2F) / 3F;
    }

    /** Launch velocity in blocks per tick, or 0 when the charge is too short to throw. */
    public static float velocity(int ticksHeld) {
        if (ticksHeld < MIN_CHARGE_TICKS) return 0F;
        return MIN_VELOCITY + (MAX_VELOCITY - MIN_VELOCITY) * charge(ticksHeld);
    }
}
