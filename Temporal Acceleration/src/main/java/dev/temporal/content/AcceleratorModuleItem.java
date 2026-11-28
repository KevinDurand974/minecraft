package dev.temporal.content;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Installs onto the clicked host, NOT into the neighboring block position. */
public final class AcceleratorModuleItem extends Item {
    private final int tier;
    public AcceleratorModuleItem(int tier, Properties properties) { super(properties); this.tier = tier; }
    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) { return useOn(context); }
    @Override public InteractionResult useOn(UseOnContext context) { return ModuleInteractions.install(context, tier); }
}
