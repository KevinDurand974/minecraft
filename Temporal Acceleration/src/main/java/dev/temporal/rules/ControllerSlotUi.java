package dev.temporal.rules;

/** Inventory selection gestures and accessible, non-color-only link status indicators. */
public final class ControllerSlotUi {
    public record Indicator(int color, String icon) {}

    public static boolean selects(int button, boolean shift) {
        return button == 1 || button == 0 && shift;
    }

    public static boolean identifies(int button, boolean control) { return button == 1 && control; }

    /** Wheel-up selects the previous slot, wheel-down the next, including wraparound. */
    public static int scrolledSlot(int slot, double scrollY) {
        return scrolledSlot(slot, scrollY, ControllerRules.BASE_SLOTS);
    }
    public static int scrolledSlot(int slot, double scrollY, int availableSlots) {
        if (!Double.isFinite(scrollY) || scrollY == 0) return slot;
        int count = Math.clamp(availableSlots, ControllerRules.BASE_SLOTS, ControllerRules.SLOTS);
        return Math.floorMod(slot + (scrollY > 0 ? -1 : 1), count);
    }

    public static Indicator indicator(int status) {
        return switch (status) {
            case 1 -> new Indicator(0xFF67CE88, "+");
            case 2 -> new Indicator(0xFFE8B05A, ">");
            case 3 -> new Indicator(0xFFD5C36A, "?");
            case 4 -> new Indicator(0xFFE77878, "!");
            case 5 -> new Indicator(0xFFB08AE0, "=");
            default -> new Indicator(0xFF687582, "-");
        };
    }

    private ControllerSlotUi() {}
}
