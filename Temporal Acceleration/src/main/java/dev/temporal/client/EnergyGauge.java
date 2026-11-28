package dev.temporal.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class EnergyGauge {
    static void draw(GuiGraphicsExtractor g, Font font, int x, int y, int height, int stored, int capacity, boolean starved) {
        int color = starved ? 0xFFEB7575 : 0xFF69E6AE;
        g.fill(x, y, x + 18, y + height, 0xFF344453);
        g.fill(x + 1, y + 1, x + 17, y + height - 1, 0xFF10191F);
        int fill = (int) ((long) Math.clamp(stored, 0, capacity) * (height - 4) / Math.max(1, capacity));
        g.fill(x + 2, y + height - 2 - fill, x + 16, y + height - 2, color);
        ModuleWidgets.smallText(g, font, Component.literal("RF"), x + 3, y - 10, color, .7F);
    }
    static boolean hovered(int mx, int my, int x, int y, int height) { return mx >= x && mx < x + 18 && my >= y && my < y + height; }
    static List<Component> tooltip(int stored, int capacity, int rate) {
        return List.of(Component.literal(String.format(java.util.Locale.ROOT, "%,d / %,d RF", stored, capacity)),
                Component.literal(String.format(java.util.Locale.ROOT, "%,d RF/t", rate)));
    }
    private EnergyGauge() {}
}
