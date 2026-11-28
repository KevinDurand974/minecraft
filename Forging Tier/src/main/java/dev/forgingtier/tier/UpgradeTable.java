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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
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
    public static final UpgradeTable EMPTY = new UpgradeTable(List.of());

    /** A tier with its resolved tools. {@code tools} maps a tool type to its items; the first one is produced. */
    public record Tier(Identifier id, int rank, MaterialSpec material, int xpCost,
                       Map<String, List<Item>> tools, boolean discovered) {
        public Component displayName() {
            String path = id.getPath();
            String last = path.substring(path.lastIndexOf('/') + 1);
            return Component.translatableWithFallback(
                    "tier." + id.getNamespace() + "." + path.replace('/', '.'), prettify(last));
        }
    }

    private record Slot(Tier tier, String type) {}

    public record Upgrade(Tier target, ItemStack result, int xpCost) {}

    /**
     * One JEI entry per target tier: every lower-tier tool/weapon + material → the matching tool of the target tier.
     * {@code inputs} and {@code outputs} are parallel lists (same index = same upgrade).
     */
    public record Display(Tier target, List<Item> inputs, List<Item> outputs, List<Item> materials, int xpCost) {}

    private final List<Tier> tiers;
    private final Map<Item, Slot> byItem = new HashMap<>();

    private UpgradeTable(List<Tier> tiers) {
        this.tiers = List.copyOf(tiers);
        for (Tier tier : this.tiers)
            tier.tools().forEach((type, items) -> items.forEach(item -> byItem.putIfAbsent(item, new Slot(tier, type))));
    }

    public List<Tier> tiers() {
        return tiers;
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
            if (tier.rank() > from.tier().rank() && tier.tools().containsKey(from.type()) && tier.material().test(right))
                best = tier;
        }
        if (best == null) return Optional.empty();

        // Keep every component (enchantments, name, trims, custom data...) and the wear ratio.
        ItemStack result = left.transmuteCopy(best.tools().get(from.type()).getFirst(), 1);
        result.setDamageValue(UpgradeMath.scaledDamage(left.getDamageValue(), left.getMaxDamage(), result.getMaxDamage()));
        return Optional.of(new Upgrade(best, result, scaledXp(best)));
    }

    public List<Display> displays() {
        List<Display> out = new ArrayList<>();
        for (Tier target : tiers) {
            List<Item> materials = target.material().displayItems();
            if (materials.isEmpty()) continue;
            List<Item> inputs = new ArrayList<>();
            List<Item> outputs = new ArrayList<>();
            // Lowest tiers first, then by tool type, so the cycle reads wood pickaxe, wood axe, ..., stone pickaxe...
            for (Tier lower : tiers) {
                if (lower.rank() >= target.rank()) continue;
                target.tools().forEach((type, results) -> {
                    for (Item input : lower.tools().getOrDefault(type, List.of())) {
                        inputs.add(input);
                        outputs.add(results.getFirst());
                    }
                });
            }
            if (!inputs.isEmpty())
                out.add(new Display(target, List.copyOf(inputs), List.copyOf(outputs), materials, scaledXp(target)));
        }
        return out;
    }

    private static int scaledXp(Tier tier) {
        return UpgradeMath.clampXp((int) Math.round(tier.xpCost() * ForgingConfig.xpMultiplier()));
    }

    // ---------------------------------------------------------------- building

    private static UpgradeTable build(Registry<TierDefinition> registry) {
        List<String> types = ForgingConfig.toolTypes().stream().map(s -> s.toLowerCase(Locale.ROOT).trim())
                .distinct().sorted(Comparator.comparingInt(String::length).reversed()).toList();
        Set<Item> excluded = new HashSet<>();
        for (String id : ForgingConfig.excludedItems()) {
            Identifier parsed = Identifier.tryParse(id);
            if (parsed != null) BuiltInRegistries.ITEM.getOptional(parsed).ifPresent(excluded::add);
        }

        // Item path -> items (vanilla first, then by namespace) for "<material>_<type>" lookups.
        Map<String, List<Item>> byPath = new HashMap<>();
        BuiltInRegistries.ITEM.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<ResourceKey<Item>, Item> e) -> !e.getKey().identifier().getNamespace().equals("minecraft"))
                        .thenComparing(e -> e.getKey().identifier().toString()))
                .forEach(e -> byPath.computeIfAbsent(e.getKey().identifier().getPath(), k -> new ArrayList<>()).add(e.getValue()));

        Set<Item> claimed = new HashSet<>();
        List<Tier> tiers = new ArrayList<>();

        List<Map.Entry<ResourceKey<TierDefinition>, TierDefinition>> defs = new ArrayList<>(registry.entrySet());
        defs.sort(Comparator.comparingInt((Map.Entry<ResourceKey<TierDefinition>, TierDefinition> e) -> e.getValue().rank())
                .thenComparing(e -> e.getKey().identifier().toString()));
        for (var entry : defs) {
            TierDefinition def = entry.getValue();
            Map<String, List<Item>> tools = new LinkedHashMap<>();
            def.tools().forEach((type, ids) -> {
                for (Identifier id : ids) {
                    BuiltInRegistries.ITEM.getOptional(id)
                            .filter(item -> usable(item, excluded) && claimed.add(item))
                            .ifPresent(item -> tools.computeIfAbsent(type.toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(item));
                }
            });
            def.auto().ifPresent(material -> {
                for (String type : types)
                    for (Item item : byPath.getOrDefault(material + "_" + type, List.of()))
                        if (usable(item, excluded) && claimed.add(item))
                            tools.computeIfAbsent(type, k -> new ArrayList<>()).add(item);
            });
            if (tools.isEmpty()) continue;
            List<String> material = !def.material().isEmpty() ? def.material()
                    : def.auto().map(a -> List.of("#c:storage_blocks/" + a)).orElse(List.of());
            int xp = def.xpCost().orElseGet(() -> UpgradeMath.defaultXpCost(def.rank()));
            tiers.add(new Tier(entry.getKey().identifier(), def.rank(), MaterialSpec.parse(material), xp, freeze(tools), false));
        }

        if (ForgingConfig.discoverUnknown()) tiers.addAll(discover(tiers, types, excluded, claimed));

        tiers.sort(Comparator.comparingInt(Tier::rank).thenComparing(t -> t.id().toString()));
        LOG.info("Forging Tier: {} tiers resolved ({} auto-discovered)", tiers.size(),
                tiers.stream().filter(Tier::discovered).count());
        for (Tier tier : tiers)
            LOG.info("  {} rank={} xp={} material={} tools={}{}", tier.id(), tier.rank(), tier.xpCost(),
                    tier.material().displayItems().size() + " item(s)", tier.tools().keySet(),
                    tier.discovered() ? " [auto]" : "");
        return new UpgradeTable(tiers);
    }

    /** Groups unclaimed "<material>_<type>" tools whose material has a storage block tag. */
    private static List<Tier> discover(List<Tier> known, List<String> types, Set<Item> excluded, Set<Item> claimed) {
        Map<String, Map<String, List<Item>>> groups = new LinkedHashMap<>();
        BuiltInRegistries.ITEM.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().identifier().toString()))
                .forEach(e -> {
                    Item item = e.getValue();
                    if (claimed.contains(item) || !usable(item, excluded)) return;
                    String path = e.getKey().identifier().getPath();
                    for (String type : types) { // longest suffix first
                        String suffix = "_" + type;
                        if (path.endsWith(suffix) && path.length() > suffix.length()) {
                            String material = path.substring(0, path.length() - suffix.length());
                            groups.computeIfAbsent(material, k -> new LinkedHashMap<>())
                                    .computeIfAbsent(type, k -> new ArrayList<>()).add(item);
                            return;
                        }
                    }
                });

        List<UpgradeMath.Anchor> anchors = known.stream()
                .sorted(Comparator.comparingInt(Tier::rank))
                .map(t -> new UpgradeMath.Anchor(t.rank(), referenceDurability(t.tools())))
                .toList();
        List<Tier> found = new ArrayList<>();
        groups.forEach((material, tools) -> {
            Identifier tagId = Identifier.tryParse("c:storage_blocks/" + material);
            if (tagId == null) return;
            TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
            if (!BuiltInRegistries.ITEM.getTagOrEmpty(tag).iterator().hasNext()) return;
            tools.values().forEach(claimed::addAll);
            int rank = UpgradeMath.interpolateRank(anchors, referenceDurability(tools));
            Identifier id = Identifier.tryParse(ForgingTier.ID + ":auto/" + material);
            if (id == null) return;
            found.add(new Tier(id, rank, new MaterialSpec(List.of(), List.of(tag)),
                    UpgradeMath.defaultXpCost(rank), freeze(tools), true));
        });
        return found;
    }

    private static int referenceDurability(Map<String, List<Item>> tools) {
        List<Item> pickaxes = tools.get("pickaxe");
        if (pickaxes != null && !pickaxes.isEmpty()) return new ItemStack(pickaxes.getFirst()).getMaxDamage();
        int max = 0;
        for (List<Item> items : tools.values()) for (Item item : items) max = Math.max(max, new ItemStack(item).getMaxDamage());
        return max;
    }

    private static boolean usable(Item item, Set<Item> excluded) {
        return !excluded.contains(item) && new ItemStack(item).isDamageableItem();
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
