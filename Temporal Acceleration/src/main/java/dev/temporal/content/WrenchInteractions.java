package dev.temporal.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;

/** Attachment-first wrench use, restricted to our machines and the normal player break hooks. */
final class WrenchInteractions {
    private WrenchInteractions() {}
    static boolean machine(BlockState state) {
        return state.is(ModContent.CONTROLLER_BLOCK.get()) || state.is(ModContent.GENERATOR_BLOCK.get())
                || state.is(ModContent.PROTECTOR_BLOCK.get());
    }
    static InteractionResult use(UseOnContext context) {
        var attachment = ModuleInteractions.open(context);
        if (attachment != InteractionResult.PASS) return attachment;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player))
            return InteractionResult.PASS;
        var pos = context.getClickedPos();
        if (!machine(level.getBlockState(pos))) return InteractionResult.PASS;
        if (!ModuleInteractions.mayUse(player, level, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        if (player.isShiftKeyDown())
            return dismantle(player, level, pos) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        var state = level.getBlockState(pos);
        if (!state.hasProperty(HorizontalMachineBlock.FACING)) return InteractionResult.PASS;
        var rotated = state.rotate(Rotation.CLOCKWISE_90);
        return level.setBlock(pos, rotated, Block.UPDATE_ALL) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    /** Native player-removal sequence with the actual wrench tool, including offhand use.
     * Container removal drops contents itself: never manually drop a second copy.
     * RF/burn progress are world data, not portable item data. */
    static boolean dismantle(ServerPlayer player, ServerLevel level, BlockPos pos) {
        var tool = player.getMainHandItem().is(ModContent.WRENCH) ? player.getMainHandItem() : player.getOffhandItem();
        if (!tool.is(ModContent.WRENCH) || !ModuleInteractions.mayUse(player, level, pos)) return false;
        var state = level.getBlockState(pos);
        if (!machine(state)) return false;
        var module = AcceleratorModules.get(level).at(pos);
        if (module != null && !ModuleInteractions.owns(module, player)) return false;
        if (!player.mayUseItemAt(pos, module == null ? net.minecraft.core.Direction.UP : module.face(), tool)) return false;
        var entity = level.getBlockEntity(pos);
        var event = CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state);
        if (event.isCanceled() || level.getBlockState(pos) != state || level.getBlockEntity(pos) != entity) return false;
        ItemStack destroyedWith = tool.copy();
        var adjusted = state.getBlock().playerWillDestroy(level, pos, state, player);
        boolean harvest = !player.preventsBlockDrops();
        if (!adjusted.onDestroyedByPlayer(level, pos, player, destroyedWith.copy(), harvest, level.getFluidState(pos))) return false;
        adjusted.getBlock().destroy(level, pos, adjusted);
        if (harvest) adjusted.getBlock().playerDestroy(level, player, pos, adjusted, entity, destroyedWith);
        return true;
    }
}
