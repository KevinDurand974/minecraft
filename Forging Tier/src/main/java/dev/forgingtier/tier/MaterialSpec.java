package dev.forgingtier.tier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The block(s) that must sit in the anvil's right slot to reach a tier: plain item ids, item tags and/or
 * {@code *:<path>} wildcards (an item with that exact path from any mod).
 */
public record MaterialSpec(List<Item> items, List<TagKey<Item>> tags, List<String> anyNamespace) {
    public static final MaterialSpec NONE = new MaterialSpec(List.of(), List.of(), List.of());

    public MaterialSpec(List<Item> items, List<TagKey<Item>> tags) {
        this(items, tags, List.of());
    }

    /**
     * Parses {@code "minecraft:iron_block"} / {@code "#c:storage_blocks/iron"} / {@code "*:compressed_cobblestone"}
     * entries; invalid or unknown ones are skipped.
     */
    public static MaterialSpec parse(List<String> entries) {
        List<Item> items = new ArrayList<>();
        List<TagKey<Item>> tags = new ArrayList<>();
        List<String> anyNamespace = new ArrayList<>();
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.startsWith("*:")) {
                String path = entry.substring(2);
                if (Identifier.isValidPath(path)) anyNamespace.add(path);
                continue;
            }
            boolean tag = entry.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? entry.substring(1) : entry);
            if (id == null) continue;
            if (tag) tags.add(TagKey.create(Registries.ITEM, id));
            else BuiltInRegistries.ITEM.getOptional(id).ifPresent(items::add);
        }
        return new MaterialSpec(List.copyOf(items), List.copyOf(tags), List.copyOf(anyNamespace));
    }

    public boolean test(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (items.contains(stack.getItem())) return true;
        for (TagKey<Item> tag : tags) if (stack.is(tag)) return true;
        return !anyNamespace.isEmpty() && anyNamespace.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
    }

    /** Every item currently accepted, for display (needs bound tags). */
    public List<Item> displayItems() {
        Set<Item> out = new LinkedHashSet<>(items);
        for (TagKey<Item> tag : tags)
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) out.add(holder.value());
        if (!anyNamespace.isEmpty())
            for (Item item : BuiltInRegistries.ITEM)
                if (anyNamespace.contains(BuiltInRegistries.ITEM.getKey(item).getPath())) out.add(item);
        return List.copyOf(out);
    }

    /** Back to the text form accepted by {@link #parse}. */
    public List<String> entries() {
        List<String> out = new ArrayList<>();
        for (Item item : items) out.add(BuiltInRegistries.ITEM.getKey(item).toString());
        for (TagKey<Item> tag : tags) out.add("#" + tag.location());
        for (String path : anyNamespace) out.add("*:" + path);
        return out;
    }

    public boolean isEmpty() {
        return displayItems().isEmpty();
    }
}
