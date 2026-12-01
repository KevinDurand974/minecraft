package dev.friendlylibrary.content;

import dev.friendlylibrary.rules.EnchantPoints;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Mutable, click-ordered enchantment selection. Rules come only from the registry (max level, compatibility). */
public final class Selection {
    private final LinkedHashMap<Holder<Enchantment>, Integer> levels = new LinkedHashMap<>();

    private static int ceiling(Holder<Enchantment> e, LibraryStock stock) {
        return EnchantPoints.maxAffordableLevel(stock.points(LibraryStock.id(e)), e.value().getMaxLevel());
    }

    private boolean compatibleWithOthers(Holder<Enchantment> e) {
        for (Holder<Enchantment> other : levels.keySet()) {
            if (!other.equals(e) && !Enchantment.areCompatible(e, other)) return false;
        }
        return true;
    }

    public boolean increment(Holder<Enchantment> e, LibraryStock stock) {
        int next = levels.getOrDefault(e, 0) + 1;
        if (next > ceiling(e, stock) || !compatibleWithOthers(e)) return false;
        levels.put(e, next);
        return true;
    }

    public boolean decrement(Holder<Enchantment> e) {
        Integer cur = levels.get(e);
        if (cur == null) return false;
        if (cur <= 1) levels.remove(e); else levels.put(e, cur - 1);
        return true;
    }

    public boolean isSelectable(Holder<Enchantment> e, LibraryStock stock) {
        return levels.getOrDefault(e, 0) + 1 <= ceiling(e, stock) && compatibleWithOthers(e);
    }

    public boolean clampTo(LibraryStock stock) {
        boolean changed = false;
        for (Iterator<Map.Entry<Holder<Enchantment>, Integer>> it = levels.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            int allowed = ceiling(entry.getKey(), stock);
            if (entry.getValue() > allowed) {
                changed = true;
                if (allowed <= 0) it.remove(); else entry.setValue(allowed);
            }
        }
        return changed;
    }

    public long totalPoints() {
        long total = 0;
        for (int level : levels.values()) total = EnchantPoints.addSaturating(total, EnchantPoints.points(level));
        return total;
    }

    public boolean isEmpty() { return levels.isEmpty(); }
    public Map<Holder<Enchantment>, Integer> levels() { return Collections.unmodifiableMap(levels); }
    public void clear() { levels.clear(); }

    public ItemStack toBook() {
        if (levels.isEmpty()) return ItemStack.EMPTY;
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        levels.forEach(mutable::set);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
        book.set(DataComponents.REPAIR_COST, EnchantPoints.repairCost(totalPoints()));
        return book;
    }
}
