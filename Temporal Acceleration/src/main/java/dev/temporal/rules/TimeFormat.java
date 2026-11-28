package dev.temporal.rules;

/** Compact human-readable duration; stored units remain game ticks internally. */
public final class TimeFormat {
    private TimeFormat() {}

    public static String format(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int remainder = seconds % 60;
        StringBuilder text = new StringBuilder();
        if (hours > 0) {
            text.append(hours).append(" h");
        }
        if (minutes > 0) {
            if (!text.isEmpty()) text.append(' ');
            text.append(minutes).append(" min");
        }
        if (remainder > 0 || text.isEmpty()) {
            if (!text.isEmpty()) text.append(' ');
            text.append(remainder).append(" s");
        }
        return text.toString();
    }
}
