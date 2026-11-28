package dev.temporal.content;

import dev.temporal.rules.LinkArea;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/** Two-corner area link. Endpoints may be any block; only eligible interior targets are accelerated. */
public final class AdvancedTargetLinkItem extends TargetLinkItem {
    public AdvancedTargetLinkItem(Properties properties) { super(properties); }
    public static CompoundTag selection(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
    public static LinkArea preview(ItemStack stack, String dimension, BlockPos cursor) {
        if (!(stack.getItem() instanceof AdvancedTargetLinkItem)) return null;
        var tag = selection(stack);
        if (!dimension.equals(tag.getStringOr("temporal_dimension", "")) || !tag.contains("temporal_area_a")) return null;
        BlockPos a = BlockPos.of(tag.getLongOr("temporal_area_a", 0));
        BlockPos b = tag.getBooleanOr("temporal_selecting", false) && cursor != null ? cursor
                : tag.contains("temporal_area_end") ? BlockPos.of(tag.getLongOr("temporal_area_end", 0)) : a;
        return new LinkArea(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();
        if (player.isSpectator() || !player.mayUseItemAt(clicked, context.getClickedFace(), stack)) return InteractionResult.FAIL;
        String dimension = level.dimension().identifier().toString();
        var tag = selection(stack);
        boolean second = dimension.equals(tag.getStringOr("temporal_dimension", ""))
                && tag.getBooleanOr("temporal_selecting", false) && tag.contains("temporal_area_a");
        if (!second) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> {
                data.putString("temporal_dimension", dimension);
                data.putLong("temporal_area_a", clicked.asLong());
                data.putBoolean("temporal_selecting", true);
                data.remove("temporal_position"); data.remove("temporal_incarnation"); data.remove("temporal_area_end");
            });
            player.sendSystemMessage(Component.translatable("message.temporal.area_start", clicked.getX(), clicked.getY(), clicked.getZ()));
            return InteractionResult.SUCCESS;
        }
        BlockPos a = BlockPos.of(tag.getLongOr("temporal_area_a", 0));
        var area = new LinkArea(a.getX(), a.getY(), a.getZ(), clicked.getX(), clicked.getY(), clicked.getZ());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> {
            data.putLong("temporal_area_end", clicked.asLong());
            if (area.valid()) {
                data.putLong("temporal_position", a.asLong());
                data.putString("temporal_incarnation", UUID.randomUUID().toString());
                data.putBoolean("temporal_selecting", false);
            }
        });
        player.sendSystemMessage(Component.translatable(area.valid() ? "message.temporal.area_bound" : "message.temporal.area_oversized", area.volume()));
        return area.valid() ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
}
