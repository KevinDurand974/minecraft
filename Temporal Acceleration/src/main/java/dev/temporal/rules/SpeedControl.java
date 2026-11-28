package dev.temporal.rules;

/** Shared percentage controls: baseline 100%, sliders in whole 100-point steps; typed values stay precise. */
public final class SpeedControl {
    public static final int MIN = 100;
    public static final int STEP = 100;

    public static int clamp(int value, int ceiling) { return Math.clamp(value, MIN, Math.max(MIN, ceiling)); }
    public static int sliderMaximum(int ceiling) { return Math.max(MIN, ceiling / STEP * STEP); }
    public static int fromSlider(double position, int ceiling) {
        int steps = (sliderMaximum(ceiling) - MIN) / STEP;
        return MIN + (int) Math.round(Math.clamp(position, 0, 1) * steps) * STEP;
    }
    public static int move(int value, int ceiling, boolean right) {
        int base = Math.floorDiv(value, STEP) * STEP;
        int next = right ? base + STEP : value == base ? base - STEP : base;
        return Math.clamp(next, MIN, sliderMaximum(ceiling));
    }
    public static double position(int value, int ceiling) {
        int span = sliderMaximum(ceiling) - MIN;
        return span == 0 ? 0 : Math.clamp((value - (double) MIN) / span, 0, 1);
    }
    private SpeedControl() {}
}
