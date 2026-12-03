package dev.friendlylibrary.client;

import dev.friendlylibrary.content.LibraryMenu;
import dev.friendlylibrary.content.LibraryStock;
import dev.friendlylibrary.content.Selection;
import dev.friendlylibrary.network.LibraryPackets;
import dev.friendlylibrary.rules.EnchantPoints;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Library screen: a search box above the scrollable enchantment list on the left, deposit slot and output slot on the
 * right, player inventory below. Every rule shown here (greyed lines, max level) is evaluated with the shared {@link Selection} rules,
 * rebuilt from the last server sync, so the client never disagrees with the server.
 */
final class LibraryScreen extends AbstractContainerScreen<LibraryMenu> {
    private static final int WIDTH = 232, HEIGHT = 208;
    private static final int SEARCH_Y = 18, SEARCH_H = 12;
    private static final int LIST_X = 8, LIST_Y = SEARCH_Y + SEARCH_H + 2, LIST_W = 184, ROW_H = 12, ROWS = 6;
    private static final int LIST_H = ROWS * ROW_H + 2;
    private static final int BAR_X = 195, BAR_W = 6;
    private static final int LEVEL_W = 24;

    private static final int PANEL = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, SHADE = 0xFF555555, EDGE = 0xFF000000;
    private static final int LIST_BG = 0xFF231D2B, LIST_EDGE = 0xFF373737, ROW_HOVER = 0xFF3A3147;
    private static final int TEXT = 0xFFE8E2D4, CURSE = 0xFFE87070, GREY = 0xFF6F6879, POINTS = 0xFFB9A9E3;
    private static final int LEVEL = 0xFFFFD25A, LEVEL_BG = 0xFF161219, NONE = 0xFF8A8494;

    private record Line(Holder<Enchantment> holder, Identifier id, long points, int level, int ceiling,
                        boolean selectable, boolean curse, Component name) {}

    private final Collator collator = Collator.getInstance(Locale.ROOT);
    private List<Line> lines = List.of();
    private LibraryStock builtStock;
    private Map<Identifier, Integer> builtSelection;
    private String builtLanguage;
    private String builtQuery;
    /** All enchantments in stock; {@link #lines} is the subset matching the search. */
    private int stockedCount;
    private EditBox search;
    private String query = "";
    private int scroll;
    private int handledButton = -1;

    LibraryScreen(LibraryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        collator.setStrength(Collator.SECONDARY);
        titleLabelX = 8;
        titleLabelY = 6;
        inventoryLabelX = LibraryMenu.INV_X;
        inventoryLabelY = LibraryMenu.INV_Y - 11;
    }

    // ---- model ----

    private static Optional<? extends Holder<Enchantment>> resolve(HolderLookup.RegistryLookup<Enchantment> registry, Identifier id) {
        return registry.get(ResourceKey.create(Registries.ENCHANTMENT, id));
    }

    /** Rebuilds the visible lines when the synced state (or the language) changed. */
    private void rebuild() {
        LibraryStock stock = menu.clientStock();
        Map<Identifier, Integer> synced = menu.clientSelection();
        String language = minecraft.options.languageCode;
        if (stock == builtStock && synced == builtSelection && language.equals(builtLanguage) && query.equals(builtQuery)) return;
        builtStock = stock;
        builtSelection = synced;
        builtLanguage = language;
        builtQuery = query;
        if (minecraft.level == null) { lines = List.of(); return; }
        var registry = minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

        // Replay the server selection through the shared rules, in click order.
        Selection selection = new Selection();
        synced.forEach((id, level) -> resolve(registry, id).ifPresent(holder -> {
            for (int i = 0; i < level; i++) if (!selection.increment(holder, stock)) break;
        }));

        List<Line> next = new ArrayList<>();
        stock.entries().forEach((id, points) -> {
            if (points == null || points <= 0) return;
            resolve(registry, id).ifPresent(holder -> {
                int level = selection.levels().getOrDefault(holder, 0);
                int ceiling = EnchantPoints.maxAffordableLevel(points, holder.value().getMaxLevel());
                next.add(new Line(holder, id, points, level, ceiling, selection.isSelectable(holder, stock),
                        holder.is(EnchantmentTags.CURSE), holder.value().description()));
            });
        });
        stockedCount = next.size();
        String needle = normalize(query.strip());
        if (!needle.isEmpty())
            next.removeIf(line -> !normalize(line.name().getString()).contains(needle) && !line.id().getPath().contains(needle));
        next.sort(Comparator.comparing(Line::curse)
                .thenComparing((Line line) -> line.name().getString(), collator)
                .thenComparing(line -> line.id().toString()));
        lines = List.copyOf(next);
        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    /** Lower case without accents, so "eclat" finds "Éclat". */
    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private int maxScroll() { return Math.max(0, lines.size() - ROWS); }

    @Override protected void init() {
        super.init();
        search = new EditBox(font, leftPos + LIST_X + 4, topPos + SEARCH_Y + 2, BAR_X + BAR_W - LIST_X - 8, 9,
                Component.translatable("screen.friendly_enchanting_library.search"));
        search.setBordered(false);
        search.setMaxLength(50);
        search.setTextColor(TEXT);
        search.setHint(Component.translatable("screen.friendly_enchanting_library.search").withColor(NONE));
        search.setValue(query);
        search.setResponder(value -> { query = value; scroll = 0; rebuild(); });
        addRenderableWidget(search);
        builtStock = null;
        rebuild();
    }

    @Override protected void containerTick() {
        super.containerTick();
        rebuild();
    }

    // ---- input ----

    private boolean overList(double x, double y) {
        return x >= leftPos + LIST_X && x < leftPos + BAR_X + BAR_W && y >= topPos + LIST_Y && y < topPos + LIST_Y + LIST_H;
    }

    /** Index into {@link #lines} under the mouse, or -1. */
    private int lineAt(double x, double y) {
        double rx = x - (leftPos + LIST_X + 1), ry = y - (topPos + LIST_Y + 1);
        if (rx < 0 || rx >= LIST_W - 2 || ry < 0 || ry >= ROWS * ROW_H) return -1;
        int index = scroll + (int) (ry / ROW_H);
        return index < lines.size() ? index : -1;
    }

    private boolean overSearch(double x, double y) {
        return x >= leftPos + LIST_X && x < leftPos + BAR_X + BAR_W && y >= topPos + SEARCH_Y && y < topPos + SEARCH_Y + SEARCH_H;
    }

    /** While typing, letters must not trigger inventory / hotbar keys (E closes the screen); Escape still closes. */
    @Override public boolean keyPressed(KeyEvent event) {
        if (search.isFocused() && !event.isEscape()) {
            search.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (overSearch(event.x(), event.y())) {
            setFocused(search);
            search.setFocused(true);
            if (event.button() == 1) search.setValue(""); // Right click clears, like the creative search.
            search.mouseClicked(event, doubleClick); // Places the cursor.
            return true;
        }
        search.setFocused(false);
        int index = lineAt(event.x(), event.y());
        if (index >= 0 && (event.button() == 0 || event.button() == 1)) {
            Line line = lines.get(index);
            boolean up = event.button() == 0;
            if (up ? line.selectable() : line.level() > 0) {
                ClientPacketDistributor.sendToServer(new LibraryPackets.Adjust(menu.containerId, line.id(), up));
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
            }
            handledButton = event.button();
            return true; // A list click never reaches slot handling.
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return handledButton >= 0 || super.mouseDragged(event, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (handledButton == event.button()) { handledButton = -1; return true; }
        return super.mouseReleased(event);
    }

    @Override public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (overList(x, y) && Double.isFinite(scrollY) && scrollY != 0) {
            scroll = Math.clamp(scroll - (long) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    // ---- text helpers ----

    /** Roman numeral through the same {@code enchantment.level.N} keys {@link Enchantment#getFullname} uses. */
    private static Component numeral(int level) {
        String key = "enchantment.level." + level;
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(Integer.toString(level));
    }

    private static String exact(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    /** Short point count for the list; the tooltip shows the exact value. */
    private static String compact(long value) {
        if (value < 100_000) return Long.toString(value);
        String[] units = {"k", "M", "G", "T", "P", "E"};
        double scaled = value;
        int unit = -1;
        while (scaled >= 1000 && unit < units.length - 1) { scaled /= 1000; unit++; }
        return String.format(Locale.ROOT, scaled >= 100 ? "%.0f%s" : "%.1f%s", scaled, units[unit]);
    }

    private String fit(String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    // ---- drawing ----

    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        g.fill(x + 1, y + 1, x + w - 3, y + 3, LIGHT);
        g.fill(x + 1, y + 1, x + 3, y + h - 3, LIGHT);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, SHADE);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, SHADE);
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        g.fill(x, y, x + 17, y + 17, LIGHT);
        g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        super.extractBackground(g, mouseX, mouseY, tick);
        int x = leftPos, y = topPos;
        panel(g, x, y, imageWidth, imageHeight);
        for (var s : menu.slots) slot(g, x + s.x, y + s.y);

        // Deposit -> output arrow.
        int ax = x + LibraryMenu.DEPOSIT_X + 7, top = y + LibraryMenu.DEPOSIT_Y + 21, bottom = y + LibraryMenu.OUTPUT_Y - 5;
        g.fill(ax, top, ax + 2, bottom, SHADE);
        for (int i = 0; i < 4; i++) g.fill(ax - 3 + i, bottom - 3 + i, ax + 5 - i, bottom - 2 + i, SHADE);

        // Search box, the full width of list + scrollbar.
        int sx = x + LIST_X, sy = y + SEARCH_Y, sRight = x + BAR_X + BAR_W;
        g.fill(sx, sy, sRight, sy + SEARCH_H, search.isFocused() ? 0xFF8C7FA6 : LIST_EDGE);
        g.fill(sx + 1, sy + 1, sRight - 1, sy + SEARCH_H - 1, LIST_BG);

        // List box.
        int lx = x + LIST_X, ly = y + LIST_Y;
        g.fill(lx, ly, lx + LIST_W, ly + LIST_H, LIST_EDGE);
        g.fill(lx + 1, ly + 1, lx + LIST_W - 1, ly + LIST_H - 1, LIST_BG);
        if (maxScroll() > 0) { // Only when the list overflows: an empty track reads as a stray bar.
            int bx = x + BAR_X;
            g.fill(bx, ly, bx + BAR_W, ly + LIST_H, LIST_EDGE);
            g.fill(bx + 1, ly + 1, bx + BAR_W - 1, ly + LIST_H - 1, LIST_BG);
            int track = LIST_H - 2, thumb = Math.max(8, track * ROWS / lines.size());
            int ty = ly + 1 + (track - thumb) * scroll / maxScroll();
            g.fill(bx + 1, ty, bx + BAR_W - 1, ty + thumb, 0xFF8C7FA6);
        }

        if (lines.isEmpty()) {
            Component empty = Component.translatable(stockedCount > 0 ? "screen.friendly_enchanting_library.no_match"
                    : "screen.friendly_enchanting_library.empty");
            int wrap = LIST_W - 16;
            g.textWithWordWrap(font, empty, lx + 8, ly + LIST_H / 2 - font.lineHeight, wrap, NONE, false);
            return;
        }
        int hovered = lineAt(mouseX, mouseY);
        for (int row = 0; row < ROWS && scroll + row < lines.size(); row++) {
            int index = scroll + row;
            Line line = lines.get(index);
            int rx = lx + 1, ry = ly + 1 + row * ROW_H, right = lx + LIST_W - 1;
            if (index == hovered) g.fill(rx, ry, right, ry + ROW_H, ROW_HOVER);
            int ty = ry + (ROW_H - font.lineHeight) / 2 + 1;

            boolean dim = !line.selectable() && line.level() == 0;
            int levelX = right - LEVEL_W - 2;
            g.fill(levelX, ry + 1, levelX + LEVEL_W, ry + ROW_H - 1, LEVEL_BG);
            Component level = line.level() > 0 ? numeral(line.level()) : Component.literal("-");
            int levelColor = line.level() > 0 ? (line.selectable() ? LEVEL : 0xFFC9A646) : NONE;
            g.text(font, level, levelX + (LEVEL_W - font.width(level)) / 2, ty, levelColor, false);

            String points = Component.translatable("screen.friendly_enchanting_library.points", compact(line.points())).getString();
            int pointsX = levelX - 4 - font.width(points);
            g.text(font, points, pointsX, ty, dim ? GREY : POINTS, false);

            int nameColor = dim ? GREY : line.curse() ? CURSE : TEXT;
            g.text(font, fit(line.name().getString(), pointsX - 6 - (rx + 3)), rx + 3, ty, nameColor, false);
        }
    }

    @Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (menu.getCarried().isEmpty()) {
            int index = lineAt(mouseX, mouseY);
            if (index >= 0) {
                g.setComponentTooltipForNextFrame(font, tooltip(lines.get(index)), mouseX, mouseY);
                return;
            }
            var hovered = hoveredSlot;
            if (hovered != null && !hovered.hasItem()) {
                String key = hovered.index == LibraryMenu.DEPOSIT_SLOT ? "screen.friendly_enchanting_library.deposit_hint"
                        : hovered.index == LibraryMenu.OUTPUT_SLOT ? "screen.friendly_enchanting_library.output_hint" : null;
                if (key != null) {
                    g.setComponentTooltipForNextFrame(font, List.of(Component.translatable(key)), mouseX, mouseY);
                    return;
                }
            }
        }
        super.extractTooltip(g, mouseX, mouseY);
    }

    private List<Component> tooltip(Line line) {
        List<Component> tip = new ArrayList<>();
        tip.add(line.level() > 0 ? Enchantment.getFullname(line.holder(), line.level())
                : line.name().copy().withStyle(line.curse() ? ChatFormatting.RED : ChatFormatting.WHITE));
        tip.add(Component.translatable("screen.friendly_enchanting_library.stock", exact(line.points())).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("screen.friendly_enchanting_library.max_level", numeral(line.ceiling())).withStyle(ChatFormatting.AQUA));
        if (!line.selectable()) {
            boolean maxed = line.level() >= line.ceiling();
            tip.add(Component.translatable(maxed ? "screen.friendly_enchanting_library.max_reached"
                    : "screen.friendly_enchanting_library.incompatible").withStyle(maxed ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
        tip.add(Component.translatable("screen.friendly_enchanting_library.click_hint").withStyle(ChatFormatting.DARK_GRAY));
        return tip;
    }
}
