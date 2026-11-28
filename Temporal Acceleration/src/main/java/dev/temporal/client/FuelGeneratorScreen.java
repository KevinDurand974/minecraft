package dev.temporal.client;

import dev.temporal.content.FuelGeneratorMenu;
import dev.temporal.rules.MachinePower;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Approved two-card layout, using synchronized values and native, unscaled item slots. */
final class FuelGeneratorScreen extends AbstractContainerScreen<FuelGeneratorMenu> {
    FuelGeneratorScreen(FuelGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 248, 216);
    }
    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value).replace(',', ' '); }
    private void text(GuiGraphicsExtractor g, Component text, int x, int y, int color, float scale) {
        ModuleWidgets.smallText(g, font, text, x, y, color, scale);
    }
    private void right(GuiGraphicsExtractor g, Component text, int x, int y, int color, float scale) {
        text(g, text, x - (int) Math.ceil(font.width(text)*scale), y, color, scale);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Labels are panel-local; backgrounds below use absolute screen coordinates.
        float titleScale = Math.min(1, 148F / Math.max(1, font.width(title)));
        text(g, title, 24, 10, 0xFFE1E9E6, titleScale);
        right(g, Component.literal(number(menu.rate()) + " RF/t"), 237, 10, 0xFFD9BA7D, .85F);
        text(g, playerInventoryTitle, 43, 118, 0xFFB2C1C7, .85F);
        var stored = Component.literal(number(menu.energy()) + " RF");
        text(g, stored, 108, 54, 0xFFDDF3E9, Math.min(1.25F, 115F / Math.max(1, font.width(stored))));
        right(g, Component.literal("/ " + number(MachinePower.GENERATOR_CAPACITY) + " RF"), 226, 88, 0xFF91A6B0, .65F);
        var burn = Component.translatable("screen.temporal.generator_burn", burnPercent());
        text(g, burn, 48 - (int)(font.width(burn)*.65F/2), 102, 0xFFA1ADB1, .65F);
        boolean paused = menu.rate() <= 0 || MachinePower.GENERATOR_CAPACITY-menu.energy() < menu.rate();
        String status = menu.remaining() <= 0 ? "idle" : paused ? "paused" : "producing";
        var statusText = Component.translatable("screen.temporal.generator_" + status);
        text(g, statusText, 117, 100, 0xFFDBBC83, Math.min(.75F, 110F / Math.max(1, font.width(statusText))));
    }
    private int burnPercent() {
        return menu.duration() <= 0 ? 0 : (int) Math.clamp((long)menu.remaining()*100 / menu.duration(), 0, 100);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        super.extractBackground(g, mouseX, mouseY, tick);
        int x=leftPos, y=topPos;
        ModuleWidgets.panel(g, x, y, imageWidth, imageHeight, 0xFFE7BB61);
        g.fill(x+8,y+8,x+12,y+19,0xFFEDA34E); g.fill(x+13,y+11,x+17,y+19,0xFFEDA34E);
        g.fill(x+9,y+35,x+87,y+112,0xFF192732); g.fill(x+96,y+35,x+239,y+112,0xFF192732);
        g.fill(x+35,y+53,x+61,y+79,0xFF71828A); g.fill(x+36,y+54,x+60,y+78,0xFF0E1920);
        for (int i=1;i<menu.slots.size();i++) {
            var slot=menu.slots.get(i); int sx=x+slot.x, sy=y+slot.y;
            g.fill(sx-1,sy-1,sx+16,sy+16,0xFF61737E); g.fill(sx,sy,sx+16,sy+16,0xFF12202A);
        }
        boolean burning=menu.remaining()>0;
        int flame=burning ? 0xFFF0A247 : 0xFF53626B;
        g.fill(x+46,y+82,x+49,y+89,flame); g.fill(x+45,y+85,x+51,y+90,flame);
        if (burning) g.fill(x+47,y+86,x+49,y+90,0xFFF5D376);
        g.fill(x+19,y+95,x+77,y+99,0xFF0C1820);
        int burn=burnPercent()*58/100;
        if (burn>0) g.fill(x+19,y+95,x+19+burn,y+99,0xFFDAA25B);
        g.fill(x+108,y+75,x+227,y+84,0xFF0A171C);
        int fill=(int)((long)Math.clamp(menu.energy(),0,MachinePower.GENERATOR_CAPACITY)*117/MachinePower.GENERATOR_CAPACITY);
        if (fill>0) {
            g.fill(x+109,y+76,x+109+fill,y+83,0xFF68C9A5);
            g.fill(x+109,y+76,x+109+fill,y+77,0xFFB7EAD4);
        }
        g.fill(x+109,y+101,x+112,y+104,burning ? 0xFFDBA45C : 0xFF53626B);
    }
    private boolean hovered(int mx,int my,int x,int y,int w,int h) {
        return mx>=leftPos+x && mx<leftPos+x+w && my>=topPos+y && my<topPos+y+h;
    }
    @Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (menu.getCarried().isEmpty()) {
            if (hovered(mouseX,mouseY,96,35,143,77)) {
                g.setComponentTooltipForNextFrame(font, EnergyGauge.tooltip(menu.energy(),MachinePower.GENERATOR_CAPACITY,menu.rate()),mouseX,mouseY); return;
            }
            if (hovered(mouseX,mouseY,19,81,58,29)) {
                g.setComponentTooltipForNextFrame(font,java.util.List.of(Component.translatable("screen.temporal.burn_remaining",menu.remaining())),mouseX,mouseY); return;
            }
        }
        super.extractTooltip(g,mouseX,mouseY);
    }
}
