package dev.temporal.mixin;

import dev.temporal.content.LinkAnchors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Observe actual chunk mutations, including commands and changes without loot events. */
@Mixin(LevelChunk.class)
abstract class LinkedTargetMutationMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void temporal$targetChanged(BlockPos pos, BlockState state, int flags,
            CallbackInfoReturnable<BlockState> callback) {
        BlockState previous = callback.getReturnValue();
        if (previous != null && previous.getBlock() != state.getBlock()
                && ((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
            LinkAnchors.get(level).invalidate(pos);
        }
    }
}
