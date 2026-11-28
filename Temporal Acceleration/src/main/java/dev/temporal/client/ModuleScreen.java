package dev.temporal.client;

import dev.temporal.network.ModulePackets;
import dev.temporal.rules.ModuleSettings;
import dev.temporal.rules.ModuleAutoSave;
import dev.temporal.rules.SpeedControl;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Client controls only; the server rechecks ownership, reach, wrench, identity and tier ceilings. */
final class ModuleScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 248;
    private final ModulePackets.Editor editor;
    private ModuleWidgets.NumberInput horizontal;
    private ModuleWidgets.NumberInput vertical;
    private ModuleWidgets.NumberInput speed;
    private ValueSlider horizontalSlider;
    private ValueSlider verticalSlider;
    private ValueSlider speedSlider;
    private final ModuleAutoSave autoSave;

    ModuleScreen(ModulePackets.Editor editor) {
        super(ModuleSettings.isProtector(editor.module().tier()) ? Component.translatable("block.temporal.temporal_protector")
                : ModuleSettings.isCreative(editor.module().tier())
                ? Component.translatable("screen.temporal.creative_module")
                : Component.translatable("screen.temporal.module", editor.module().tier() + 1));
        this.editor = editor;
        autoSave = new ModuleAutoSave(editor.module().horizontalRadius(), editor.module().verticalRadius(),
                editor.module().speedPercent(), editor.maxHorizontalRadius(), editor.maxVerticalRadius(), editor.maxSpeed(),
                ModuleSettings.minimumSpeed(editor.module().tier()));
    }

    @Override protected void init() {
        // Keep pending text when Minecraft rebuilds the widgets after resizing the window.
        String horizontalText = horizontal == null ? Integer.toString(editor.module().horizontalRadius()) : horizontal.getValue();
        String verticalText = vertical == null ? Integer.toString(editor.module().verticalRadius()) : vertical.getValue();
        String speedText = speed == null ? Integer.toString(editor.module().speedPercent()) : speed.getValue();
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - panelHeight()) / 2;
        horizontal = field(x + 204, y + 46, 2, "screen.temporal.horizontal_radius", horizontalText);
        vertical = field(x + 204, y + 98, 2, "screen.temporal.vertical_radius", verticalText);
        speed = field(x + 204, y + 150, 6, "screen.temporal.speed", speedText);
        horizontalSlider = slider(x + 16, y + 46, editor.maxHorizontalRadius(), horizontal, "screen.temporal.horizontal_radius", false);
        verticalSlider = slider(x + 16, y + 98, editor.maxVerticalRadius(), vertical, "screen.temporal.vertical_radius", false);
        speedSlider = slider(x + 16, y + 150, editor.maxSpeed(), speed, "screen.temporal.speed", true);
        horizontal.setResponder(s -> validate());
        vertical.setResponder(s -> validate());
        speed.setResponder(s -> validate());
        speed.visible = speed.active = speedSlider.visible = !protector();
        if (protector()) speedSlider.active = false;
        int accent = ModuleSettings.color(editor.module().tier());
        var close = addRenderableWidget(new ModuleWidgets.Action(x + 272, y + 5, 20, 20,
                Component.translatable("screen.temporal.close"), accent, b -> onClose(), () -> false, true));
        close.setTooltip(Tooltip.create(Component.translatable("screen.temporal.close")));
        // The accessible name stays localized; only the visual label is a cross.
        addRenderableWidget(new ModuleWidgets.Action(x + 16, y + (protector() ? 160 : 212), 268, 20, zoneText(), accent, b -> {
            autoSave.flush().ifPresent(this::send);
            ModuleRenderer.toggleZone(editor.module().id()); b.setMessage(zoneText());
        }, () -> ModuleRenderer.zoneVisible(editor.module().id()), false));
        validate();
    }

    private boolean protector() { return ModuleSettings.isProtector(editor.module().tier()); }
    private int minimumRadius() { return ModuleSettings.minimumRadius(editor.module().tier()); }
    private int panelHeight() { return protector() ? 196 : PANEL_HEIGHT; }

    private ValueSlider slider(int x, int y, int max, ModuleWidgets.NumberInput input, String label, boolean percent) {
        return addRenderableWidget(new ValueSlider(x, y, percent ? ModuleSettings.minimumSpeed(editor.module().tier()) : minimumRadius(), max,
                Math.clamp(number(input), percent ? ModuleSettings.minimumSpeed(editor.module().tier()) : minimumRadius(), max), percent,
                ModuleSettings.color(editor.module().tier()), label, value -> input.setValue(Integer.toString(value))));
    }

    private ModuleWidgets.NumberInput field(int x, int y, int digits, String label, String value) {
        var field = new ModuleWidgets.NumberInput(font, x, y, 80, 20, Component.translatable(label),
                ModuleSettings.color(editor.module().tier()));
        field.setMaxLength(digits);
        field.setFilter(s -> s.isEmpty() || s.matches("[0-9]{1," + digits + "}"));
        field.setValue(value);
        return addRenderableWidget(field);
    }

    private Component zoneText() {
        return Component.translatable(ModuleRenderer.zoneVisible(editor.module().id())
                ? "screen.temporal.hide_zone" : "screen.temporal.show_zone");
    }

    private static int number(EditBox field) {
        try { return Integer.parseInt(field.getValue()); } catch (NumberFormatException e) { return -1; }
    }

    private void validate() {
        validateField(horizontal, horizontalSlider, editor.maxHorizontalRadius());
        validateField(vertical, verticalSlider, editor.maxVerticalRadius());
        validateField(speed, speedSlider, editor.maxSpeed());
        if (number(horizontal) >= minimumRadius() && number(vertical) >= minimumRadius())
            autoSave.changed(number(horizontal), number(vertical), number(speed));
    }

    private void validateField(ModuleWidgets.NumberInput input, ValueSlider slider, int max) {
        int value = number(input);
        boolean valid = value >= (input == speed ? ModuleSettings.minimumSpeed(editor.module().tier()) : minimumRadius()) && value <= max;
        input.valid(valid);
        input.setTextColor(valid ? ModuleWidgets.TEXT : ModuleWidgets.ERROR);
        // Reflect text without invoking slider callbacks or overwriting invalid/partial input.
        slider.reflect(value);
    }

    private void send(ModuleAutoSave.Values values) {
        ClientPacketDistributor.sendToServer(new ModulePackets.Edit(editor.module().pos(), editor.module().id(),
                values.horizontalRadius(), values.verticalRadius(), values.speedPercent(), false));
    }

    @Override public void tick() {
        super.tick();
        autoSave.tick().ifPresent(this::send);
    }

    @Override public void onClose() {
        autoSave.flush().ifPresent(this::send);
        super.onClose();
    }

    @Override public void removed() {
        autoSave.flush().ifPresent(this::send);
        super.removed();
    }

    @Override public boolean keyPressed(KeyEvent event) {
        // Let text entry and widget navigation handle their own keys first, as in inventory screens.
        if (super.keyPressed(event)) return true;
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - panelHeight()) / 2;
        int color = ModuleSettings.color(editor.module().tier());
        ModuleWidgets.panel(graphics, x, y, PANEL_WIDTH, panelHeight(), color);
        graphics.centeredText(font, title, x + 140, y + 12, color);
        graphics.text(font, Component.translatable("screen.temporal.horizontal_radius"), x + 16, y + 32, 0xFFFFFFFF);
        graphics.text(font, Component.translatable("screen.temporal.vertical_radius"), x + 16, y + 84, 0xFFFFFFFF);
        if (!protector()) graphics.text(font, Component.translatable("screen.temporal.speed"), x + 16, y + 136, 0xFFFFFFFF);
        graphics.text(font, Component.literal(minimumRadius() + "–" + editor.maxHorizontalRadius()), x + 16, y + 70, 0xFFB0B7C4);
        graphics.text(font, Component.literal(minimumRadius() + "–" + editor.maxVerticalRadius()), x + 16, y + 122, 0xFFB0B7C4);
        if (!protector()) graphics.text(font, Component.literal("100–" + editor.maxSpeed() + "%"), x + 16, y + 174, 0xFFB0B7C4);
        int width = 2 * Math.clamp(number(horizontal), 0, editor.maxHorizontalRadius()) + 1;
        int height = 2 * Math.clamp(number(vertical), 0, editor.maxVerticalRadius()) + 1;
        graphics.text(font, Component.literal(width + "×" + height + "×" + width), x + 16, y + (protector() ? 142 : 194), 0xFFB0B7C4);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private static final class ValueSlider extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final boolean percent;
        private final int accent;
        private final IntConsumer changed;
        private final String label;
        private int displayed;

        ValueSlider(int x, int y, int min, int max, int initial, boolean percent, int accent, String label, IntConsumer changed) {
            super(x, y, 180, 20, Component.empty(), max == min ? 0 : (initial - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.percent = percent;
            this.accent = accent;
            this.changed = changed;
            this.label = label;
            displayed = initial;
            if (percent) value = SpeedControl.position(initial, max);
            active = percent ? SpeedControl.sliderMaximum(max) > min : max > min;
            updateMessage();
        }

        void reflect(int number) {
            displayed = Math.clamp(number, min, max);
            value = percent ? SpeedControl.position(number, max)
                    : max == min ? 0 : (displayed - min) / (double) (max - min);
            updateMessage();
        }

        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
            int x = getX();
            int y = getY();
            int color = active ? accent : ModuleWidgets.MUTED;
            // Focus is indicated on the handle, never by an outline around the slider.
            g.centeredText(net.minecraft.client.Minecraft.getInstance().font, getMessage(),
                    x + getWidth() / 2, y + 1, active ? ModuleWidgets.TEXT : ModuleWidgets.MUTED);
            int knob = x + (int) (value * (getWidth() - 8));
            g.fill(x + 4, y + 15, x + getWidth() - 4, y + 18, 0xFF354351);
            g.fill(x + 4, y + 15, knob + 4, y + 18, ModuleWidgets.tint(color, 180));
            ModuleWidgets.frame(g, knob, y + 12, 8, 8, color,
                    active && isHoveredOrFocused() ? ModuleWidgets.tint(color, 130) : 0xFF111923);
            g.fill(knob + 3, y + 14, knob + 5, y + 18, color);
            handleCursor(g);
        }

        @Override public boolean keyPressed(KeyEvent event) {
            if (!active) return false;
            if (canChangeValue && (event.isLeft() || event.isRight())) {
                if (percent) {
                    int next = SpeedControl.move(displayed, max, event.isRight());
                    reflect(next);
                    changed.accept(next);
                } else {
                    // Radius controls still move by one block.
                    setValue(ModuleWidgets.step(selected() - min, max - min, event.isRight()) / (double) (max - min));
                }
                return true;
            }
            return super.keyPressed(event);
        }

        @Override protected MutableComponent createNarrationMessage() {
            var name = Component.translatable(label);
            return Component.translatable("gui.narrate.slider", name.append(": ").append(getMessage()));
        }

        private int selected() { return percent ? SpeedControl.fromSlider(value, max) : min + (int) Math.round(value * (max - min)); }
        @Override protected void updateMessage() {
            setMessage(Component.literal(displayed + (percent ? "%" : "")));
        }
        @Override protected void applyValue() {
            int next = selected();
            reflect(next);
            changed.accept(next);
        }
    }
}
