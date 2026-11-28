package dev.temporal.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Shared flat, tier-tinted controls; vanilla retains input handling, focus and narration. */
final class ModuleWidgets {
    static final int SURFACE = 0xFF111923;
    static final int TEXT = 0xFFE3EDF5;
    static final int MUTED = 0xFF8C9CAC;
    static final int ERROR = 0xFFFF7777;

    private ModuleWidgets() {}

    static int step(int current, int max, boolean right) {
        return Math.clamp(current + (right ? 1 : -1), 0, max);
    }

    static int tint(int accent, int alpha) {
        return (Math.clamp(alpha, 0, 255) << 24) | (accent & 0xFFFFFF);
    }

    static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int edge, int fill) {
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    static void smallText(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, tint(color, 255));
        g.pose().popMatrix();
    }

    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int accent) {
        accent = tint(accent, 255);
        g.fill(x + 4, y + 5, x + w + 4, y + h + 5, 0x66000000);
        frame(g, x - 2, y - 2, w + 4, h + 4, tint(accent, 55), 0xFF090E15);
        frame(g, x, y, w, h, tint(accent, 120), SURFACE);
        g.fill(x + 1, y + 1, x + w - 1, y + 28, 0xFF1A2532);
        g.fill(x + 12, y + 28, x + w - 12, y + 29, tint(accent, 100));
        // Short corner brackets instead of the stock beveled Minecraft frame.
        for (int dx : new int[] {0, w - 10}) {
            g.fill(x + dx, y, x + dx + 10, y + 2, accent);
            g.fill(x + dx, y + h - 2, x + dx + 10, y + h, accent);
        }
        g.fill(x, y, x + 2, y + 9, accent);
        g.fill(x + w - 2, y, x + w, y + 9, accent);
        g.fill(x, y + h - 9, x + 2, y + h, accent);
        g.fill(x + w - 2, y + h - 9, x + w, y + h, accent);
    }

    static final class Action extends Button {
        private final int accent;
        private final BooleanSupplier selected;
        private final boolean closeIcon;
        private float textScale = 1;

        Action small() { textScale = .75F; return this; }

        Action(int x, int y, int width, int height, Component text, int accent,
                Button.OnPress action, BooleanSupplier selected, boolean closeIcon) {
            super(x, y, width, height, text, action, Button.DEFAULT_NARRATION);
            this.accent = tint(accent, 255);
            this.selected = selected;
            this.closeIcon = closeIcon;
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
            boolean highlighted = active && isHoveredOrFocused();
            boolean on = selected.getAsBoolean();
            int edge = !active ? 0xFF303943 : highlighted || on ? accent : tint(accent, 95);
            frame(g, getX(), getY(), getWidth(), getHeight(), edge,
                    highlighted ? 0xFF263544 : on ? 0xFF1C2B37 : 0xFF17212D);
            if (on) g.fill(getX() + 1, getY() + getHeight() - 3,
                    getX() + getWidth() - 1, getY() + getHeight() - 1, accent);
            int textColor = active ? highlighted || on ? accent : TEXT : MUTED;
            if (closeIcon) {
                // Symmetric pixel strokes avoid the font glyph's asymmetric bearing/baseline.
                int left = getX() + (getWidth() - 8) / 2;
                int top = getY() + (getHeight() - 8) / 2;
                for (int i = 0; i < 8; i++) {
                    g.fill(left + i, top + i, left + i + 1, top + i + 1, textColor);
                    g.fill(left + 7 - i, top + i, left + 8 - i, top + i + 1, textColor);
                }
            } else {
                var font = Minecraft.getInstance().font;
                smallText(g, font, getMessage(), getX() + (getWidth() - (int) (font.width(getMessage()) * textScale)) / 2,
                        getY() + (getHeight() - (int) (8 * textScale)) / 2, textColor, textScale);
            }
        }
    }

    static final class NumberInput extends EditBox {
        private final int accent;
        private boolean valid = true;

        NumberInput(Font font, int x, int y, int width, int height, Component label, int accent) {
            super(font, x, y, width, height, label);
            this.accent = tint(accent, 255);
            // Retain vanilla's four-pixel inset and vertically centered text/cursor geometry.
            setBordered(true);
        }

        void valid(boolean valid) { this.valid = valid; }

        // Suppress only the stock background sprite; preserve the bordered input's inner width.
        @Override public boolean isBordered() { return false; }
        @Override public int getInnerWidth() { return getWidth() - 8; }

        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
            int edge = !valid ? ERROR : isFocused() ? accent : tint(accent, isHovered() ? 150 : 75);
            frame(g, getX(), getY(), getWidth(), getHeight(), edge, 0xFF0B111A);
            if (isFocused()) g.fill(getX() + 1, getY() + getHeight() - 2,
                    getX() + getWidth() - 1, getY() + getHeight() - 1, valid ? accent : ERROR);
            super.extractWidgetRenderState(g, mouseX, mouseY, tick);
        }
    }
}
