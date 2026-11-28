package dev.forgingtier.tier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tool/weapon kinds recognised by item-name suffix, grouped into {@link Category categories} (one JEI tab each).
 * Config entries are {@code "pickaxe|pick"}: the first name is the kind, the others are aliases (Botania's
 * {@code manasteel_pick} is still a pickaxe). An item only upgrades into the same kind.
 */
public final class ToolTypes {
    /** JEI tab a kind is listed under. Add a constant (plus its config list and lang key) for a new tab. */
    public enum Category {
        TOOLS("tools"),
        WEAPONS("weapons"),
        ARMOR("armor");

        private final String id;

        Category(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }

    /** Popular vanilla + modded tools (Mekanism Tools, Botania, Just Dire Things...). */
    public static final List<String> DEFAULT_TOOLS = List.of(
            "pickaxe|pick", "axe", "shovel|spade", "hoe",
            "paxel|aiot", "hammer", "excavator", "sickle", "mattock", "multitool");

    /** Popular vanilla + modded weapons (Farmer's Delight, Spartan Weaponry, Simply Swords...). */
    public static final List<String> DEFAULT_WEAPONS = List.of(
            "sword", "spear", "scythe",
            "knife", "dagger", "parrying_dagger", "throwing_knife", "sai",
            "katana", "longsword", "greatsword|claymore", "rapier", "saber|sabre", "cutlass", "twinblade",
            "battleaxe|battle_axe", "greataxe", "tomahawk",
            "warhammer|war_hammer|battle_hammer", "greathammer", "flanged_mace",
            "halberd", "glaive", "warglaive", "pike", "lance", "javelin", "quarterstaff",
            "chakram", "boomerang", "longbow", "heavy_crossbow");

    /** Armor pieces (vanilla, Just Dire Things, Cyclic, Mekanism Tools, Botania, Twilight Forest...). */
    public static final List<String> DEFAULT_ARMOR = List.of("helmet|helm", "chestplate", "leggings|pants", "boots");

    /** One recognised suffix and the kind it belongs to. */
    public record Suffix(String suffix, String kind) {}

    private final List<Suffix> longestFirst;
    private final Map<String, String> kindByName = new HashMap<>();
    private final Map<String, Category> categoryByKind = new HashMap<>();

    private ToolTypes(List<Suffix> suffixes, Map<String, Category> categories) {
        this.longestFirst = suffixes.stream()
                .sorted(Comparator.comparingInt((Suffix s) -> s.suffix().length()).reversed()).toList();
        for (Suffix s : suffixes) kindByName.putIfAbsent(s.suffix(), s.kind());
        categoryByKind.putAll(categories);
    }

    public static ToolTypes defaults() {
        return parse(DEFAULT_TOOLS, DEFAULT_WEAPONS, DEFAULT_ARMOR);
    }

    public static ToolTypes parse(List<String> tools, List<String> weapons) {
        return parse(tools, weapons, List.of());
    }

    /** A kind listed in several lists goes to the last one (armor, then weapons, then tools). */
    public static ToolTypes parse(List<String> tools, List<String> weapons, List<String> armor) {
        List<Suffix> suffixes = new ArrayList<>();
        Map<String, Category> categories = new HashMap<>();
        read(tools, Category.TOOLS, suffixes, categories);
        read(weapons, Category.WEAPONS, suffixes, categories);
        read(armor, Category.ARMOR, suffixes, categories);
        return new ToolTypes(suffixes, categories);
    }

    private static void read(List<String> entries, Category category, List<Suffix> out, Map<String, Category> categories) {
        for (String entry : entries) {
            String[] names = entry.toLowerCase(Locale.ROOT).split("\\|");
            String kind = names[0].trim();
            if (kind.isEmpty()) continue;
            categories.put(kind, category);
            for (String name : names) {
                String suffix = name.trim();
                if (!suffix.isEmpty()) out.add(new Suffix(suffix, kind));
            }
        }
    }

    /** Suffixes, longest first, so "iron_battle_axe" is a battleaxe, not an "iron_battle" axe. */
    public List<Suffix> suffixes() {
        return longestFirst;
    }

    /** The kind for a name used in a tier file ("pick" → "pickaxe"); unknown names stay their own kind. */
    public String kindOf(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return kindByName.getOrDefault(key, key);
    }

    /** Kinds that are in neither list (only named in a tier file) are shown as tools. */
    public Category categoryOf(String kind) {
        return categoryByKind.getOrDefault(kind, Category.TOOLS);
    }
}
