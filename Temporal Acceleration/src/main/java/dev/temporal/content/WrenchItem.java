package dev.temporal.content;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

public final class WrenchItem extends Item {
    public WrenchItem(Properties properties) { super(properties.stacksTo(1)); }
    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) { return useOn(context); }
    @Override public InteractionResult useOn(UseOnContext context) { return WrenchInteractions.use(context); }
    @Override public boolean isCorrectToolForDrops(ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
        return WrenchInteractions.machine(state) || super.isCorrectToolForDrops(stack, state);
    }
}
