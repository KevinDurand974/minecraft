package dev.forgingtier.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.forgingtier.tier.TierConfig;
import dev.forgingtier.tier.UpgradeTable;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@code config/forgingtier-tiers.toml}: every tier and item Forging Tier found in this pack, editable. Regenerated
 * on server start and {@code /reload}: values already in the file are kept, newly found tiers and items are added.
 */
public final class TierConfigFile {
    private static final Logger LOG = LoggerFactory.getLogger(TierConfigFile.class);
    public static final String FILE_NAME = "forgingtier-tiers.toml";

    private static final String HEADER = """
            # Forging Tier: every tier and item found in this pack.
            # Regenerated on server start and on /reload: your edits are kept, new tiers and items are added.
            # Changes apply on /reload (players' JEI refreshes with it).
            #
            # Per tier:
            #   enabled  = false        -> the tier is ignored (its items cannot be upgraded nor produced)
            #   rank     = 300          -> tier order: an item upgrades into any tier of a higher rank
            #   material = ["minecraft:iron_block", "#c:storage_blocks/iron", "*:compressed_cobblestone"]
            #              -> right-slot block(s): item id, #item tag, or *:<path> (that path from any mod)
            #   xp_cost  = -1           -> anvil levels, -1 = levelCost from forgingtier-server.toml
            # Per item, under [tiers."<tier>".items]:
            #   "mod:item" = "pickaxe"  -> enabled, with its tool kind (only same-kind items upgrade into each other)
            #   "mod:item" = false      -> disabled in this tier
            #   "mod:item" = true       -> enabled, kind guessed from the name
            # Adding an item to another tier moves it there. A section with a new tier id creates a custom tier.

            """;

    private TierConfigFile() {}

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }

    /** The file's settings; empty when it does not exist yet; {@code Optional.empty()} when it cannot be read. */
    public static Optional<TierConfig> read() {
        Path path = path();
        if (!Files.exists(path)) return Optional.of(TierConfig.EMPTY);
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            CommentedConfig toml = TomlFormat.instance().createParser().parse(reader);
            return Optional.of(fromToml(toml));
        } catch (Exception e) {
            LOG.error("Forging Tier: cannot read {} (fix or delete it); keeping the previous settings: {}", path, e.getMessage());
            return Optional.empty();
        }
    }

    static TierConfig fromToml(UnmodifiableConfig toml) {
        Map<String, TierConfig.Section> sections = new LinkedHashMap<>();
        if (toml.valueMap().get("tiers") instanceof UnmodifiableConfig tiers) {
            tiers.valueMap().forEach((id, value) -> {
                if (!(value instanceof UnmodifiableConfig tier)) return;
                Map<String, Object> v = tier.valueMap();
                Map<String, String> items = new LinkedHashMap<>();
                if (v.get("items") instanceof UnmodifiableConfig itemTable)
                    itemTable.valueMap().forEach((item, setting) -> {
                        if (setting instanceof Boolean b) items.put(item, b ? TierConfig.AUTO_KIND : TierConfig.DISABLED);
                        else if (setting instanceof String kind && !kind.isBlank()) items.put(item, kind.trim());
                    });
                sections.put(id, new TierConfig.Section(
                        Optional.ofNullable(v.get("enabled") instanceof Boolean b ? b : null),
                        Optional.ofNullable(v.get("rank") instanceof Number n ? n.intValue() : null),
                        Optional.ofNullable(v.get("material") instanceof List<?> list
                                ? list.stream().map(String::valueOf).toList() : null),
                        Optional.ofNullable(v.get("xp_cost") instanceof Number n ? n.intValue() : null),
                        items));
            });
        }
        return new TierConfig(sections);
    }

    /** Rewrites the file: the user's values first, then everything resolved in this pack that is not in it yet. */
    public static void write(TierConfig file, UpgradeTable table) {
        Map<String, UpgradeTable.Tier> resolved = new LinkedHashMap<>();
        for (UpgradeTable.Tier tier : table.resolvedTiers()) resolved.put(tier.id().toString(), tier);
        Set<String> inEffect = new HashSet<>();
        for (UpgradeTable.Tier tier : table.tiers()) inEffect.add(tier.id().toString());

        // Where each item lives: the tier it comes from, unless the user enabled it in another one (a move, which
        // wins just like in UpgradeTable.applyConfig). Listed only there, so a move cleans up its old entry.
        Map<String, String> origin = new LinkedHashMap<>();
        resolved.forEach((id, tier) -> tier.tools().values().forEach(list -> list.forEach(item ->
                origin.putIfAbsent(BuiltInRegistries.ITEM.getKey(item).toString(), id))));
        Map<String, String> home = new LinkedHashMap<>();
        file.tiers().forEach((id, section) -> section.items().forEach((item, kind) -> {
            if (kind.equals(TierConfig.DISABLED)) return;
            String current = home.get(item);
            if (current == null || (current.equals(origin.get(item)) && !id.equals(origin.get(item)))) home.put(item, id);
        }));

        List<String> ids = new ArrayList<>(resolved.keySet());
        for (String id : file.tiers().keySet()) if (!resolved.containsKey(id)) ids.add(id);
        ids.sort(Comparator.comparingInt((String id) -> rankOf(id, file, resolved)).thenComparing(id -> id));

        CommentedConfig root = TomlFormat.newConfig(LinkedHashMap::new);
        CommentedConfig tiers = TomlFormat.newConfig(LinkedHashMap::new);
        root.valueMap().put("tiers", tiers);
        for (String id : ids) {
            UpgradeTable.Tier base = resolved.get(id);
            TierConfig.Section section = file.tiers().get(id);
            CommentedConfig out = TomlFormat.newConfig(LinkedHashMap::new);
            out.valueMap().put("enabled", section != null ? section.isEnabled() : true);
            out.valueMap().put("rank", rankOf(id, file, resolved));
            out.valueMap().put("material", section != null && section.material().isPresent() ? section.material().get()
                    : base != null ? base.material().entries() : List.of());
            out.valueMap().put("xp_cost", section != null && section.xpCost().isPresent() ? section.xpCost().get()
                    : base != null ? base.xpCost().orElse(-1) : -1);

            CommentedConfig items = TomlFormat.newConfig(LinkedHashMap::new);
            if (section != null) section.items().forEach((item, kind) -> {
                if (!kind.equals(TierConfig.DISABLED) && !id.equals(home.get(item))) return; // moved elsewhere
                items.valueMap().put(item, toToml(kind));
            });
            if (base != null)
                base.tools().forEach((kind, list) -> {
                    for (Item item : list) {
                        String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
                        String movedTo = home.get(itemId);
                        if (items.valueMap().containsKey(itemId) || (movedTo != null && !movedTo.equals(id))) continue;
                        items.valueMap().put(itemId, kind);
                    }
                });
            out.valueMap().put("items", items);

            tiers.valueMap().put(id, out);
            tiers.setComment(List.of(id), " " + describe(id, base, section, inEffect.contains(id)));
        }

        StringWriter text = new StringWriter();
        TomlFormat.instance().createWriter().write(root, text);
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, HEADER + text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.error("Forging Tier: cannot write {}: {}", path, e.getMessage());
        }
    }

    private static int rankOf(String id, TierConfig file, Map<String, UpgradeTable.Tier> resolved) {
        TierConfig.Section section = file.tiers().get(id);
        if (section != null && section.rank().isPresent()) return section.rank().get();
        UpgradeTable.Tier base = resolved.get(id);
        return base != null ? base.rank() : 0;
    }

    private static Object toToml(String kind) {
        if (kind.equals(TierConfig.DISABLED)) return false;
        if (kind.equals(TierConfig.AUTO_KIND)) return true;
        return kind;
    }

    private static String describe(String id, UpgradeTable.Tier base, TierConfig.Section section, boolean inEffect) {
        String name = base != null ? base.displayName().getString() : id;
        if (base == null) return name + (inEffect ? " (custom tier)" : " (not found in this pack: no items)");
        String origin = base.discovered() ? " (auto-detected)" : "";
        String state = inEffect ? "" : section != null && !section.isEnabled() ? " [disabled]" : " [no items left]";
        return name + origin + state;
    }
}
