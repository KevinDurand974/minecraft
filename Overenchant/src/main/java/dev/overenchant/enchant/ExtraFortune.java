package dev.overenchant.enchant;

import dev.overenchant.Overenchant;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Extra Fortune (I-VI): multiplies the drops that Fortune already affects (x1.5 to x4), but the
 * item takes extra durability damage (x1.5 to x3). The drop bonus only exists if the tool also has
 * Fortune; the wear penalty always applies.
 */
public final class ExtraFortune {
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(
            Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(Overenchant.ID, "extra_fortune"));

    private ExtraFortune() {
    }

    /** Extra Fortune level on an item (stack or loot-context tool), 0 if absent. */
    public static int level(DataComponentGetter item) {
        return levelOf(item, KEY);
    }

    /** Level of {@code enchantment} stored on an item's enchantments component, 0 if absent. */
    public static int levelOf(DataComponentGetter item, ResourceKey<Enchantment> enchantment) {
        ItemEnchantments enchantments = item.get(DataComponents.ENCHANTMENTS);
        if (enchantments == null) {
            return 0;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (entry.getKey().is(enchantment)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }
}
