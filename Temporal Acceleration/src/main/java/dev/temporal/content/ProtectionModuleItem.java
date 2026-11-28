package dev.temporal.content;

import dev.temporal.rules.ModuleSettings;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Passive protection attachment; it never replaces the host or its block entity. */
public final class ProtectionModuleItem extends Item {
    public ProtectionModuleItem(Properties properties) { super(properties.stacksTo(64)); }
    @Override public InteractionResult onItemUseFirst(net.minecraft.world.item.ItemStack stack, UseOnContext context) {
        return useOn(context);
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        return ModuleInteractions.install(context, ModuleSettings.PROTECTION_TIER);
    }
}
