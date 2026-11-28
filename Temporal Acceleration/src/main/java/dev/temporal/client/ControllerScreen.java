package dev.temporal.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.temporal.content.ControllerMenu;
import dev.temporal.content.TargetLinkItem;
import dev.temporal.network.ControllerPackets;
import dev.temporal.rules.ControllerRules;
import dev.temporal.rules.ControllerSpeedSync;
import dev.temporal.rules.ControllerSlotUi;
import java.util.ArrayList;
import java.util.List;
import dev.temporal.rules.SpeedControl;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

final class ControllerScreen extends AbstractContainerScreen<ControllerMenu> {
    private static final int ACCENT = 0xFF55DDE0;
    private final ControllerSpeedSync[] drafts = new ControllerSpeedSync[ControllerRules.SLOTS];
    private final TargetLinkItem.Link[] links = new TargetLinkItem.Link[ControllerRules.SLOTS];
    private ModuleWidgets.NumberInput speed;
    private SpeedSlider slider;
    private int selected;
    private int delay = -1;
    private boolean reflecting;
    private int selectionButton = -1;
    private boolean upgradesVisible;

    ControllerScreen(ControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 358, 284);
        titleLabelX = 12; titleLabelY = 11;
        inventoryLabelX = 70; inventoryLabelY = 189;
        for (int i = 0; i < drafts.length; i++) {
            drafts[i] = new ControllerSpeedSync(Math.max(SpeedControl.MIN, menu.speed(i)));
            links[i] = TargetLinkItem.link(menu.getSlot(i).getItem());
        }
    }
    @Override protected void init() {
        String oldText = speed == null ? null : speed.getValue();
        menu.setUpgradePanelVisible(upgradesVisible);
        super.init();
        leftPos = (width - (upgradesVisible ? 358 : 300)) / 2;
        selectionButton = -1;
        speed = addRenderableWidget(new ModuleWidgets.NumberInput(font, leftPos + 204, topPos + 76, 80, 20,
                Component.translatable("screen.temporal.speed"), ACCENT));
        speed.setMaxLength(6);
        speed.setFilter(s -> s.isEmpty() || s.matches("[0-9]{1,6}"));
        speed.setResponder(s -> {
            int n = number();
            if (!reflecting) { delay = 4; drafts[selected].edit(n); }
            validateSpeed();
            if (slider != null) slider.reflect(n);
        });
        slider = addRenderableWidget(new SpeedSlider(leftPos + 16, topPos + 76));
        addRenderableWidget(new ModuleWidgets.Action(leftPos + 165, topPos + 5, 103, 18, zoneText(), ACCENT,
                b -> { ModuleRenderer.toggleControllerZone(menu.pos); b.setMessage(zoneText()); },
                () -> ModuleRenderer.controllerZoneVisible(menu.pos), false).small());
        var upgradesButton = addRenderableWidget(new ModuleWidgets.Action(leftPos + 270, topPos + 5, 18, 18,
                Component.literal("U"), ACCENT, b -> { upgradesVisible = !upgradesVisible; rebuildWidgets(); },
                () -> upgradesVisible, false).small());
        upgradesButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(upgradesVisible
                ? "screen.temporal.hide_upgrades" : "screen.temporal.show_upgrades")));
        reflecting = true;
        speed.setValue(oldText != null && drafts[selected].dirty() ? oldText : Integer.toString(drafts[selected].value()));
        reflecting = false;
        updateEnabled();
    }
    @Override protected boolean hasClickedOutside(double x, double y, int left, int top) {
        boolean main = x >= left && x < left + 300 && y >= top && y < top + imageHeight;
        boolean panel = upgradesVisible && x >= left + 300 && x < left + 358 && y >= top && y < top + 66;
        return !main && !panel;
    }
    private Component zoneText() { return Component.translatable(ModuleRenderer.controllerZoneVisible(menu.pos)
            ? "screen.temporal.hide_zone" : "screen.temporal.show_zone"); }
    private int number() { try { return Integer.parseInt(speed.getValue()); } catch (NumberFormatException e) { return -1; } }
    private void reflect() {
        String text = Integer.toString(Math.max(SpeedControl.MIN, drafts[selected].value()));
        reflecting = true;
        if (!speed.getValue().equals(text)) speed.setValue(text);
        reflecting = false;
    }
    private void select(int slot) {
        if (selected == slot) return;
        flush();
        selected = slot;
        setFocused(null);
        speed.setFocused(false);
        reflect();
        updateEnabled();
    }
    private void flush() {
        if (delay >= 0) {
            var current = TargetLinkItem.link(menu.getSlot(selected).getItem());
            if (links[selected] != null && Objects.equals(links[selected], current) && menu.status(selected) == 1
                    && number() >= SpeedControl.MIN && number() <= menu.ceiling()) {
                int sequence = drafts[selected].sent();
                ClientPacketDistributor.sendToServer(new ControllerPackets.Edit(menu.containerId, selected,
                        links[selected].incarnation(), number(), sequence));
            } else drafts[selected].reset(Math.max(SpeedControl.MIN, menu.speed(selected)));
        }
        delay = -1;
    }
    void acknowledge(ControllerPackets.Ack ack) {
        if (menu.containerId != ack.menuId() || !ControllerRules.validSlot(ack.slot())) return;
        var link = TargetLinkItem.link(menu.getSlot(ack.slot()).getItem());
        if (link == null || !link.equals(links[ack.slot()]) || !link.incarnation().equals(ack.expectedLink())) return;
        var draft = drafts[ack.slot()];
        if (draft.acknowledge(ack.sequence(), ack.speed()) && ack.slot() == selected && !draft.dirty()) reflect();
    }
    private void validateSpeed() {
        int ceiling = menu.ceiling();
        // A zero ceiling means the initial server menu data has not arrived yet.
        speed.valid(ceiling < SpeedControl.MIN || number() >= SpeedControl.MIN && number() <= ceiling);
    }
    private void updateEnabled() {
        boolean enabled = links[selected] != null && menu.status(selected) == 1 && menu.ceiling() >= SpeedControl.MIN;
        speed.active = enabled;
        slider.active = enabled && SpeedControl.sliderMaximum(menu.ceiling()) > SpeedControl.MIN;
        // Server ceilings can change without the text changing, so the responder alone is insufficient.
        validateSpeed();
        slider.reflect(number());
    }
    @Override protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < drafts.length; i++) {
            var current = TargetLinkItem.link(menu.getSlot(i).getItem());
            ModuleRenderer.updateTarget(menu.pos, i, current);
            if (!Objects.equals(links[i], current)) {
                links[i] = current;
                drafts[i].reset(Math.max(SpeedControl.MIN, menu.speed(i)));
                if (i == selected) { delay = -1; reflect(); }
            } else drafts[i].sync(Math.max(SpeedControl.MIN, menu.speed(i)));
        }
        if (selected >= menu.targetSlots()) select(0);
        updateEnabled();
        if (delay > 0 && --delay == 0) flush();
        if (!drafts[selected].dirty() && !speed.isFocused()) reflect();
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (ControllerSlotUi.selects(event.button(), event.hasShiftDown())) {
            for (int i = 0; i < menu.targetSlots(); i++) {
                var slot = menu.getSlot(i);
                if (event.x() >= leftPos + slot.x - 1 && event.x() < leftPos + slot.x + 17
                        && event.y() >= topPos + slot.y - 1 && event.y() < topPos + slot.y + 17) {
                    if (ControllerSlotUi.identifies(event.button(), event.hasControlDown()))
                        ModuleRenderer.toggleTarget(menu.pos, i, TargetLinkItem.link(menu.getSlot(i).getItem()));
                    else select(i);
                    setFocused(null); speed.setFocused(false);
                    selectionButton = event.button();
                    return true; // Selection must not also pick up, split or quick-move the seal.
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
    private boolean modifierDown(int left, int right) {
        return InputConstants.isKeyDown(minecraft.getWindow(), left) || InputConstants.isKeyDown(minecraft.getWindow(), right);
    }
    /** Poll the configured binding: gameplay key state is not maintained while a container is open. */
    private boolean crouchHeld() {
        var key = minecraft.options.keyShift.getKey();
        int code = key.getValue();
        if (code < 0) return false;
        if (key.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(minecraft.getWindow().handle(), code) == GLFW.GLFW_PRESS;
        if (key.getType() == InputConstants.Type.KEYSYM)
            return InputConstants.isKeyDown(minecraft.getWindow(), code);
        for (int candidate = GLFW.GLFW_KEY_SPACE; candidate <= GLFW.GLFW_KEY_LAST; candidate++) {
            if (GLFW.glfwGetKeyScancode(candidate) == code
                    && InputConstants.isKeyDown(minecraft.getWindow(), candidate)) return true;
        }
        return false;
    }
    @Override public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (Double.isFinite(scrollY) && scrollY != 0
                && modifierDown(GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)) {
            select(ControllerSlotUi.scrolledSlot(selected, scrollY, menu.targetSlots()));
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return selectionButton >= 0 || super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (selectionButton == event.button()) { selectionButton = -1; return true; }
        return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (speed != null && speed.isFocused() && event.key() != GLFW.GLFW_KEY_ESCAPE && event.key() != GLFW.GLFW_KEY_TAB) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                flush(); setFocused(null); speed.setFocused(false);
            } else speed.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
    @Override public void onClose() { flush(); super.onClose(); }
    @Override public void removed() { flush(); super.removed(); }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, titleLabelX, titleLabelY, ModuleWidgets.TEXT);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, ModuleWidgets.MUTED);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        super.extractBackground(g, mouseX, mouseY, tick);
        ModuleWidgets.panel(g, leftPos, topPos, 300, imageHeight, ACCENT);
        EnergyGauge.draw(g, font, leftPos + 20, topPos + 204, 68, menu.energy(),
                dev.temporal.rules.MachinePower.CONTROLLER_CAPACITY, menu.powerStatus() == 2);
        if (upgradesVisible) {
            ModuleWidgets.panel(g, leftPos + 300, topPos, 58, 66, ACCENT);
            ModuleWidgets.smallText(g, font, Component.translatable("screen.temporal.controller_upgrades"), leftPos + 306, topPos + 7, ModuleWidgets.MUTED, .65F);
        }
        g.text(font, Component.translatable("screen.temporal.controller_slot", selected + 1), leftPos + 20, topPos + 48, ACCENT);
        ModuleWidgets.smallText(g, font, Component.literal((menu.radius() * 2 + 1) + " × " + (menu.radius() * 2 + 1) + " × " + (menu.radius() * 2 + 1)), leftPos + 218, topPos + 33, ModuleWidgets.MUTED, .7F);
        for (int i = 0; i < ControllerRules.SLOTS; i++) {
            var slot = menu.getSlot(i);
            int x = leftPos + slot.x - 1, y = topPos + slot.y - 1;
            var indicator = ControllerSlotUi.indicator(menu.status(i));
            boolean unlocked = i < menu.targetSlots();
            g.fill(x, y, x + 18, y + 18, unlocked ? indicator.color() : 0xFF29333C);
            g.fill(x + 1, y + 1, x + 17, y + 17, !unlocked ? 0xFF10171C : i == selected ? 0xFF22313A : 0xFF15202A);
        }
        // Selection is a separate outer outline, so the status color remains visible.
        var activeSlot = menu.getSlot(selected);
        int sx = leftPos + activeSlot.x - 2, sy = topPos + activeSlot.y - 2;
        g.fill(sx, sy, sx + 20, sy + 1, ACCENT);
        g.fill(sx, sy + 19, sx + 20, sy + 20, ACCENT);
        g.fill(sx, sy, sx + 1, sy + 20, ACCENT);
        g.fill(sx + 19, sy, sx + 20, sy + 20, ACCENT);
        for (int i = ControllerRules.SLOTS; i < menu.slots.size(); i++) {
            var slot = menu.getSlot(i);
            if (!slot.isActive()) continue;
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF344453);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF15202A);
        }
    }
    private void addSlotTooltip(List<Component> lines, int slot) {
        var indicator = ControllerSlotUi.indicator(menu.status(slot));
        var heading = Component.translatable("screen.temporal.controller_slot", slot + 1);
        var link = TargetLinkItem.link(menu.getSlot(slot).getItem());
        if (link != null) heading.append(" · ").append(Component.translatable(link.end() == null
                ? "screen.temporal.controller_linked" : "screen.temporal.controller_zoned"));
        lines.add(heading.withStyle(ChatFormatting.AQUA));
        if (menu.status(slot) != 1)
            lines.add(Component.translatable("screen.temporal.controller_status_" + menu.status(slot))
                    .withStyle(style -> style.withColor(indicator.color() & 0xFFFFFF)));
        if (crouchHeld()) {
            lines.add(Component.translatable("screen.temporal.controller_slot_hint").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("screen.temporal.controller_identify_hint").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("screen.temporal.controller_scroll_hint").withStyle(ChatFormatting.GRAY));
        }
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        for (int i = 0; i < ControllerRules.SLOTS; i++) {
            if (getHoveredSlot() == menu.getSlot(i)) {
                List<Component> lines = new ArrayList<>();
                addSlotTooltip(lines, i);
                return lines;
            }
        }
        return super.getTooltipFromContainerItem(stack);
    }
    @Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (menu.getCarried().isEmpty()) {
            if (EnergyGauge.hovered(mouseX, mouseY, leftPos + 20, topPos + 204, 68)) {
                List<Component> lines = new ArrayList<>(EnergyGauge.tooltip(menu.energy(), dev.temporal.rules.MachinePower.CONTROLLER_CAPACITY, menu.consumption()));
                lines.add(Component.translatable("screen.temporal.rf_required", menu.powerCost()));
                lines.add(Component.translatable("screen.temporal.power_" + menu.powerStatus()));
                g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY); return;
            }
            for (int i = 0; i < ControllerRules.SLOTS; i++) {
                var slot = menu.getSlot(i);
                int x = leftPos + slot.x, y = topPos + slot.y;
                boolean emptySlot = i < menu.targetSlots() && !slot.hasItem() && mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17;
                if (emptySlot) {
                    List<Component> lines = new ArrayList<>();
                    addSlotTooltip(lines, i);
                    g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
                    return;
                }
            }
        }
        super.extractTooltip(g, mouseX, mouseY);
    }
    private final class SpeedSlider extends AbstractSliderButton {
        SpeedSlider(int x, int y) { super(x, y, 180, 20, Component.empty(), 0); }
        void reflect(int n) { value = SpeedControl.position(n, menu.ceiling()); updateMessage(); }
        @Override protected void updateMessage() { setMessage(Component.literal(Math.max(100, number()) + "%")); }
        @Override protected void applyValue() {
            int n = SpeedControl.fromSlider(value, menu.ceiling());
            value = SpeedControl.position(n, menu.ceiling());
            speed.setValue(Integer.toString(n)); updateMessage();
        }
        @Override public boolean keyPressed(KeyEvent event) {
            if (event.key() == GLFW.GLFW_KEY_LEFT || event.key() == GLFW.GLFW_KEY_RIGHT) {
                speed.setValue(Integer.toString(SpeedControl.move(number(), menu.ceiling(), event.key() == GLFW.GLFW_KEY_RIGHT)));
                return true;
            }
            return super.keyPressed(event);
        }
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
            int x = getX(), y = getY(), knob = x + (int) (value * (getWidth() - 8));
            int color = active ? ACCENT : 0xFF687582;
            g.centeredText(font, getMessage(), x + getWidth() / 2, y, color);
            g.fill(x + 4, y + 15, x + getWidth() - 4, y + 18, 0xFF354351);
            g.fill(x + 4, y + 15, knob + 4, y + 18, color);
            g.fill(knob, y + 11, knob + 8, y + 20, color);
        }
    }
}
