package dev.temporal.content;

import dev.temporal.rules.TimeFormat;
import dev.temporal.engine.AccelerationEngine;
import dev.temporal.engine.PlayerTimeReserve;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Access tool for a character's account. No balance or authoritative cache is stored on the item. */
public final class TimeReservoirItem extends Item {
    private final boolean creative;

    public TimeReservoirItem(Properties properties) {
        this(properties, false);
    }

    public TimeReservoirItem(Properties properties, boolean creative) {
        super(properties.stacksTo(1));
        this.creative = creative;
    }

    public boolean creative() { return creative; }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        // Intercept before the block opens its menu (furnaces/chests otherwise consume right-click).
        return useOn(context);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Synchronized crouch action (the user's key binding), not a hard-coded keyboard key.
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSpectator() || !player.mayUseItemAt(context.getClickedPos(), context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        Component message = AccelerationEngine.useReservoir(level, context.getClickedPos(), player, creative);
        if (message != null) {
            player.sendSystemMessage(message);
        }
        return InteractionResult.SUCCESS;
    }

    public static void tooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof TimeReservoirItem clock)) {
            return;
        }
        if (clock.creative()) {
            event.getToolTip().add(1, Component.translatable("tooltip.temporal.unlimited_time"));
            return;
        }
        // The viewing character supplies the balance, including when inspecting somebody else's item.
        if (event.getEntity() != null) {
            event.getToolTip().add(1, Component.translatable("tooltip.temporal.time",
                    TimeFormat.format(PlayerTimeReserve.stored(event.getEntity()))));
        }
    }
}
