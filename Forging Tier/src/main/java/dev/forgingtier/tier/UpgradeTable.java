package dev.forgingtier.tier;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.config.ForgingConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tier definitions resolved against the items and tags that actually exist in this game instance.
 * Built identically on server and client (both have the synced tier registry, items, tags and server
 * config), so the anvil preview, the server result and JEI always agree.
 */
public final class UpgradeTable {
    private static final Logger LOG = LoggerFactory.getLogger(UpgradeTable.class);
    private static final Map<Registry<TierDefinition>, UpgradeTable> CACHE = Collections.synchronizedMap(new WeakHashMap<>());
    public static final UpgradeTable EMPTY = new UpgradeTable(List.of(), List.of(), ToolTypes.defaults());

    /**
     * A tier with its resolved tools. {@code tools} maps a tool kind to its items (one per mod that provides it).
     * {@code xpCost} is the tier file's override, or empty for the configured cost.
     */
    public record Tier(Identifier id, int rank, MaterialSpec material, Optional<Integer> xpCost,
                       Map<String, List<Item>> tools, boolean discovered) {
        public Component displayName() {
            String path = id.getPath();
            String last = path.substring(path.lastIndexOf('/') + 1);
            return Component.translatableWithFallback(
                    "tier." + id.getNamespace() + "." + path.replace('/', '.'), prettify(last));
        }

        public int levelCost() {
            return UpgradeMath.clampXp(xpCost.orElseGet(ForgingConfig::levelCost));
        }
    }

    private record Slot(Tier tier, String kind) {}

    public record Upgrade(Tier target, ItemStack result, int xpCost) {}

    /**
     * One JEI entry per exact result item: every lower-tier tool that upgrades into {@code output} + the target
     * tier's material blocks → {@code output}. Only the input slot varies, so nothing has to stay in sync.
     */
    public record Display(ToolTypes.Category category, Tier target, String kind, List<Item> inputs, List<Item> materials,
                          Item output, int xpCost) {}

    private final List<Tier> tiers;
    private final List<Tier> resolved;
    private final ToolTypes types;
    private final Map<Item, Slot> byItem = new HashMap<>();

    private UpgradeTable(List<Tier> tiers, List<Tier> resolved, ToolTypes types) {
        this.tiers = List.copyOf(tiers);
        this.resolved = List.copyOf(resolved);
        this.types = types;
        for (Tier tier : this.tiers)
            tier.tools().forEach((kind, items) -> items.forEach(item -> byItem.putIfAbsent(item, new Slot(tier, kind))));
    }

    /** Tiers in effect (after {@code forgingtier-tiers.toml}), ascending rank. */
    public List<Tier> tiers() {
        return tiers;
    }

    /** Tiers as resolved from tier files and auto-detection, before {@code forgingtier-tiers.toml}. */
    public List<Tier> resolvedTiers() {
        return resolved;
    }

    public ToolTypes types() {
        return types;
    }

    // ---------------------------------------------------------------- caching

    public static UpgradeTable get(RegistryAccess access) {
        Optional<Registry<TierDefinition>> registry = access.lookup(TierDefinition.REGISTRY_KEY);
        if (registry.isEmpty()) return EMPTY;
        return CACHE.computeIfAbsent(registry.get(), UpgradeTable::build);
    }

    /** Tags, datapacks or config changed: rebuild lazily on next use. */
    public static void invalidate() {
        CACHE.clear();
    }

    // ---------------------------------------------------------------- lookup

    public Optional<Upgrade> find(ItemStack left, ItemStack right) {
        if (left.isEmpty() || right.isEmpty()) return Optional.empty();
        Slot from = byItem.get(left.getItem());
        if (from == null) return Optional.empty();
        Tier best = null;
        for (Tier tier : tiers) { // ascending rank: the last match is the best one
            if (tier.rank() > from.tier().rank() && tier.tools().containsKey(from.kind()) && tier.material().test(right))
                best = tier;
        }
        if (best == null) return Optional.empty();

        // Keep every component (enchantments, name, trims, custom data...) and the wear ratio.
        Item target = resultFor(left.getItem(), best.tools().get(from.kind()));
        ItemStack result = left.transmuteCopy(target, 1);
        if (!result.isDamageableItem()) result.remove(DataComponents.DAMAGE); // e.g. into an energy tool
        else if (left.isDamageableItem())
            result.setDamageValue(UpgradeMath.scaledDamage(left.getDamageValue(), left.getMaxDamage(), result.getMaxDamage()));
        else result.setDamageValue(0); // energy tool into a damageable one: fresh
        return Optional.of(new Upgrade(best, result, best.levelCost()));
    }

    /** Prefers the result from the input's own mod (a Spartan katana stays a Spartan katana), then vanilla. */
    private static Item resultFor(Item input, List<Item> candidates) {
        String namespace = BuiltInRegistries.ITEM.getKey(input).getNamespace();
        for (Item candidate : candidates)
            if (BuiltInRegistries.ITEM.getKey(candidate).getNamespace().equals(namespace)) return candidate;
        return candidates.getFirst(); // candidates are ordered vanilla first
    }

    public List<Display> displays() {
        List<Display> out = new ArrayList<>();
        for (Tier target : tiers) {
            List<Item> materials = target.material().displayItems();
            if (materials.isEmpty()) continue;
            target.tools().forEach((kind, results) -> {
                // Group lower-tier inputs by the exact item they become (a Spartan katana → the Spartan katana).
                Map<Item, List<Item>> inputsByOutput = new LinkedHashMap<>();
                for (Item result : results) inputsByOutput.put(result, new ArrayList<>());
                for (Tier lower : tiers) {
                    if (lower.rank() >= target.rank()) continue;
                    for (Item input : lower.tools().getOrDefault(kind, List.of()))
                        inputsByOutput.get(resultFor(input, results)).add(input);
                }
                inputsByOutput.forEach((output, inputs) -> {
                    if (!inputs.isEmpty())
                        out.add(new Display(types.categoryOf(kind), target, kind, List.copyOf(inputs), materials, output,
                                target.levelCost()));
                });
            });
        }
        return out;
    }

    // ---------------------------------------------------------------- building

    private static UpgradeTable build(Registry<TierDefinition> registry) {
        ToolTypes types = ForgingConfig.toolTypes();
        Set<Item> excluded = excludedItems();
        List<Tier> resolved = resolve(registry, types, excluded);
        List<Tier> tiers = applyConfig(resolved, TierConfig.current(), types, excluded);
        log(tiers);
        return new UpgradeTable(tiers, resolved, types);
    }

    private static Set<Item> excludedItems() {
        Set<Item> excluded = new HashSet<>();
        for (String id : ForgingConfig.excludedItems()) {
            Identifier parsed = Identifier.tryParse(id);
            if (parsed != null) BuiltInRegistries.ITEM.getOptional(parsed).ifPresent(excluded::add);
        }
        return excluded;
    }

    private static List<Tier> resolve(Registry<TierDefinition> registry, ToolTypes types, Set<Item> excluded) {

        // Item path -> items (vanilla first, then by namespace) for "<material>_<suffix>" lookups.
        Map<String, List<Item>> byPath = new HashMap<>();
        sortedItems().forEach(e -> byPath.computeIfAbsent(e.getKey().identifier().getPath(), k -> new ArrayList<>()).add(e.getValue()));

        Set<Item> claimed = new HashSet<>();
        List<Tier> tiers = new ArrayList<>();

        List<Map.Entry<ResourceKey<TierDefinition>, TierDefinition>> defs = new ArrayList<>(registry.entrySet());
        defs.sort(Comparator.comparingInt((Map.Entry<ResourceKey<TierDefinition>, TierDefinition> e) -> e.getValue().rank())
                .thenComparing(e -> e.getKey().identifier().toString()));
        for (var entry : defs) {
            TierDefinition def = entry.getValue();
            Map<String, List<Item>> tools = new LinkedHashMap<>();
            def.tools().forEach((name, ids) -> {
                for (Identifier id : ids) {
                    BuiltInRegistries.ITEM.getOptional(id)
                            .filter(item -> usable(item, excluded) && claimed.add(item))
                            .ifPresent(item -> tools.computeIfAbsent(types.kindOf(name), k -> new ArrayList<>()).add(item));
                }
            });
            for (String material : def.auto())
                for (ToolTypes.Suffix suffix : types.suffixes())
                    for (Item item : byPath.getOrDefault(material + "_" + suffix.suffix(), List.of()))
                        if (usable(item, excluded) && claimed.add(item))
                            tools.computeIfAbsent(suffix.kind(), k -> new ArrayList<>()).add(item);
            if (tools.isEmpty()) continue;
            List<String> material = !def.material().isEmpty() ? def.material()
                    : def.auto().stream().map(a -> "#c:storage_blocks/" + a).toList();
            tiers.add(new Tier(entry.getKey().identifier(), def.rank(), MaterialSpec.parse(material), def.xpCost(),
                    freeze(tools), false));
        }

        if (ForgingConfig.discoverUnknown()) tiers.addAll(discover(tiers, types, excluded, claimed));

        tiers.sort(Comparator.comparingInt(Tier::rank).thenComparing(t -> t.id().toString()));
        return tiers;
    }

    private static void log(List<Tier> tiers) {
        LOG.info("Forging Tier: {} tiers resolved ({} auto-discovered)", tiers.size(),
                tiers.stream().filter(Tier::discovered).count());
        for (Tier tier : tiers)
            LOG.info("  {} rank={} material={} tools={}{}", tier.id(), tier.rank(),
                    tier.material().displayItems().stream().map(i -> BuiltInRegistries.ITEM.getKey(i).toString()).toList(),
                    tier.tools().entrySet().stream().map(e -> e.getKey() + "x" + e.getValue().size()).toList(),
                    tier.discovered() ? " [auto]" : "");
    }

    // ---------------------------------------------------------------- forgingtier-tiers.toml

    /** A tier being edited by {@link #applyConfig}. */
    private static final class Draft {
        final Identifier id;
        int rank;
        MaterialSpec material;
        Optional<Integer> xpCost;
        final Map<String, List<Item>> tools = new LinkedHashMap<>();
        final boolean discovered;

        Draft(Identifier id, int rank, MaterialSpec material, Optional<Integer> xpCost, boolean discovered) {
            this.id = id;
            this.rank = rank;
            this.material = material;
            this.xpCost = xpCost;
            this.discovered = discovered;
        }

        void remove(Item item) {
            tools.values().forEach(items -> items.remove(item));
        }
    }

    private record Assignment(Identifier tier, String kind) {}

    /**
     * Applies the per-tier / per-item settings. An item enabled in a tier it does not come from is <em>moved</em>
     * there (an item belongs to one tier only); sections for unknown tier ids create custom tiers.
     */
    static List<Tier> applyConfig(List<Tier> resolved, TierConfig config, ToolTypes types, Set<Item> excluded) {
        if (config.tiers().isEmpty()) return resolved;
        Map<Identifier, Draft> drafts = new LinkedHashMap<>();
        Map<Item, Identifier> origin = new HashMap<>();
        for (Tier tier : resolved) {
            Draft draft = new Draft(tier.id(), tier.rank(), tier.material(), tier.xpCost(), tier.discovered());
            tier.tools().forEach((kind, items) -> {
                draft.tools.put(kind, new ArrayList<>(items));
                items.forEach(item -> origin.putIfAbsent(item, tier.id()));
            });
            drafts.put(tier.id(), draft);
        }

        Map<Item, List<Assignment>> assignments = new LinkedHashMap<>();
        Map<Identifier, List<Item>> disabled = new HashMap<>();
        config.tiers().forEach((rawId, section) -> {
            Identifier tierId = Identifier.tryParse(rawId);
            if (tierId == null) {
                LOG.warn("Forging Tier: forgingtier-tiers.toml: invalid tier id '{}'", rawId);
                return;
            }
            section.items().forEach((rawItem, kind) -> {
                Identifier itemId = Identifier.tryParse(rawItem);
                Optional<Item> item = itemId == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(itemId);
                if (item.isEmpty() || excluded.contains(item.get())) return; // mod removed, or excluded: ignore quietly
                if (kind.equals(TierConfig.DISABLED)) {
                    disabled.computeIfAbsent(tierId, k -> new ArrayList<>()).add(item.get());
                    return;
                }
                String resolvedKind = kind.equals(TierConfig.AUTO_KIND) ? guessKind(itemId.getPath(), types) : types.kindOf(kind);
                if (resolvedKind == null) {
                    LOG.warn("Forging Tier: forgingtier-tiers.toml: cannot guess the tool kind of {}; write it instead of true", itemId);
                    return;
                }
                assignments.computeIfAbsent(item.get(), k -> new ArrayList<>()).add(new Assignment(tierId, resolvedKind));
            });
            if (!drafts.containsKey(tierId) && section.items().values().stream().anyMatch(k -> !k.equals(TierConfig.DISABLED)))
                drafts.put(tierId, new Draft(tierId, section.rank().orElse(0),
                        MaterialSpec.parse(section.material().orElse(List.of())), Optional.empty(), false));
        });

        assignments.forEach((item, list) -> {
            // Listed in several tiers (e.g. still under its original tier and added to another): the move wins.
            Assignment chosen = list.stream().filter(a -> !a.tier().equals(origin.get(item))).findFirst().orElse(list.getFirst());
            drafts.values().forEach(d -> d.remove(item));
            drafts.get(chosen.tier()).tools.computeIfAbsent(chosen.kind(), k -> new ArrayList<>()).add(item);
        });
        disabled.forEach((tierId, items) -> {
            Draft draft = drafts.get(tierId);
            if (draft != null) items.forEach(draft::remove);
        });

        List<Tier> out = new ArrayList<>();
        for (Draft draft : drafts.values()) {
            TierConfig.Section section = config.tiers().get(draft.id.toString());
            if (section != null) {
                if (!section.isEnabled()) continue;
                section.rank().ifPresent(rank -> draft.rank = rank);
                section.material().ifPresent(material -> draft.material = MaterialSpec.parse(material));
                section.xpCost().ifPresent(xp -> draft.xpCost = xp < 0 ? Optional.empty() : Optional.of(xp));
            }
            draft.tools.values().removeIf(List::isEmpty);
            if (draft.tools.isEmpty()) continue;
            out.add(new Tier(draft.id, draft.rank, draft.material, draft.xpCost, freeze(draft.tools), draft.discovered));
        }
        out.sort(Comparator.comparingInt(Tier::rank).thenComparing(t -> t.id().toString()));
        return out;
    }

    /** The kind whose suffix ends the item name, or null. */
    private static String guessKind(String path, ToolTypes types) {
        for (ToolTypes.Suffix suffix : types.suffixes())
            if (path.equals(suffix.suffix()) || path.endsWith("_" + suffix.suffix())) return suffix.kind();
        return null;
    }

    /** Groups unclaimed "<material>_<suffix>" tools whose material has a storage block tag. */
    private static List<Tier> discover(List<Tier> known, ToolTypes types, Set<Item> excluded, Set<Item> claimed) {
        Map<String, Map<String, List<Item>>> groups = new LinkedHashMap<>();
        sortedItems().forEach(e -> {
            Item item = e.getValue();
            if (claimed.contains(item)) return;
            String path = e.getKey().identifier().getPath();
            for (ToolTypes.Suffix suffix : types.suffixes()) { // longest suffix first
                String tail = "_" + suffix.suffix();
                if (path.endsWith(tail) && path.length() > tail.length()) {
                    if (!usable(item, excluded)) return;
                    String material = path.substring(0, path.length() - tail.length());
                    groups.computeIfAbsent(material, k -> new LinkedHashMap<>())
                            .computeIfAbsent(suffix.kind(), k -> new ArrayList<>()).add(item);
                    return;
                }
            }
        });

        List<Tier> found = new ArrayList<>();
        groups.forEach((material, tools) -> {
            Identifier tagId = Identifier.tryParse("c:storage_blocks/" + material);
            Identifier id = Identifier.tryParse(ForgingTier.ID + ":auto/" + material);
            if (tagId == null || id == null) return;
            TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
            if (!BuiltInRegistries.ITEM.getTagOrEmpty(tag).iterator().hasNext()) return;
            tools.values().forEach(claimed::addAll);
            int rank = rankByStats(known, tools, types);
            found.add(new Tier(id, rank, new MaterialSpec(List.of(), List.of(tag)), Optional.empty(), freeze(tools), true));
        });
        return found;
    }

    private static List<Map.Entry<ResourceKey<Item>, Item>> sortedItems() {
        return BuiltInRegistries.ITEM.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<ResourceKey<Item>, Item> e) -> !e.getKey().identifier().getNamespace().equals("minecraft"))
                        .thenComparing(e -> e.getKey().identifier().toString()))
                .toList();
    }

    /** Kinds compared to rank an unknown material, in order of preference (like with like). */
    private static final List<String> REFERENCE_KINDS = List.of("pickaxe", "sword", "chestplate", "helmet", "leggings", "boots");

    /**
     * Compares one item of the new set with the same kind in every known tier (see {@link ItemStats} for the stats
     * and their order) and places the set between the weaker and the stronger ones.
     */
    private static int rankByStats(List<Tier> known, Map<String, List<Item>> tools, ToolTypes types) {
        String reference = REFERENCE_KINDS.stream().filter(tools::containsKey).findFirst()
                .orElse(tools.keySet().iterator().next());
        ToolTypes.Category category = types.categoryOf(reference);
        List<UpgradeMath.Ranked> anchors = new ArrayList<>();
        for (Tier tier : known) {
            List<Item> items = tier.tools().get(reference);
            if (items != null && !items.isEmpty())
                anchors.add(new UpgradeMath.Ranked(tier.rank(), ItemStats.of(items.getFirst(), category)));
        }
        return UpgradeMath.rankAmong(anchors, ItemStats.of(tools.get(reference).getFirst(), category));
    }

    private static boolean usable(Item item, Set<Item> excluded) {
        return !excluded.contains(item) && ItemStats.upgradeable(item);
    }

    private static Map<String, List<Item>> freeze(Map<String, List<Item>> tools) {
        Map<String, List<Item>> out = new LinkedHashMap<>();
        tools.forEach((k, v) -> out.put(k, List.copyOf(v)));
        return Collections.unmodifiableMap(out);
    }

    static String prettify(String path) {
        StringBuilder sb = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }
}
