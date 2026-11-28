package dev.forgingtier.tier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tool/weapon kinds recognised by item-name suffix. Config entries are {@code "pickaxe|pick"}: the first name is
 * the kind, the others are aliases (Botania's {@code manasteel_pick} is still a pickaxe). An item only upgrades into
 * the same kind.
 */
public final class ToolTypes {
    /** Popular vanilla + modded kinds (Farmer's Delight, Mekanism Tools, Spartan Weaponry, Simply Swords, Botania...). */
    public static final List<String> DEFAULTS = List.of(
            "pickaxe|pick", "axe", "shovel|spade", "hoe", "sword", "spear",
            "paxel|aiot", "hammer", "excavator", "sickle", "scythe", "mattock", "multitool",
            "knife", "dagger", "parrying_dagger", "throwing_knife", "sai",
            "katana", "longsword", "greatsword|claymore", "rapier", "saber|sabre", "cutlass", "twinblade",
            "battleaxe|battle_axe", "greataxe", "tomahawk",
            "warhammer|war_hammer|battle_hammer", "greathammer", "flanged_mace",
            "halberd", "glaive", "warglaive", "pike", "lance", "javelin", "quarterstaff",
            "chakram", "boomerang", "longbow", "heavy_crossbow");

    /** One recognised suffix and the kind it belongs to. */
    public record Suffix(String suffix, String kind) {}

    private final List<Suffix> longestFirst;
    private final Map<String, String> kindByName = new HashMap<>();

    private ToolTypes(List<Suffix> suffixes) {
        this.longestFirst = suffixes.stream()
                .sorted(Comparator.comparingInt((Suffix s) -> s.suffix().length()).reversed()).toList();
        for (Suffix s : suffixes) kindByName.putIfAbsent(s.suffix(), s.kind());
    }

    public static ToolTypes parse(List<String> entries) {
        List<Suffix> out = new ArrayList<>();
        for (String entry : entries) {
            String[] names = entry.toLowerCase(Locale.ROOT).split("\\|");
            String kind = names[0].trim();
            if (kind.isEmpty()) continue;
            for (String name : names) {
                String suffix = name.trim();
                if (!suffix.isEmpty()) out.add(new Suffix(suffix, kind));
            }
        }
        return new ToolTypes(out);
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
}
