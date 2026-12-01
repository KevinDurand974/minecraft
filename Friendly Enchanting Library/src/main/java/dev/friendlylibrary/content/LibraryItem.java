package dev.friendlylibrary.content;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public final class LibraryItem extends BlockItem {
    public LibraryItem(Block block, Properties properties) { super(block, properties); }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        LibraryStock stock = stack.get(ModContent.STOCK.get());
        if (stock == null || stock.isEmpty()) return;
        long total = 0;
        for (long points : stock.entries().values()) total = dev.friendlylibrary.rules.EnchantPoints.addSaturating(total, points);
        builder.accept(Component.translatable("tooltip.friendly_enchanting_library.stock", stock.entries().size(), total)
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
