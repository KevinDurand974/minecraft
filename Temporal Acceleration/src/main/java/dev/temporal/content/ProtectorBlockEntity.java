package dev.temporal.content;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** No ticker: protection cannot accelerate itself. Settings persist in AcceleratorModules. */
public final class ProtectorBlockEntity extends BlockEntity {
    public ProtectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PROTECTOR_ENTITY.get(), pos, state);
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) {
            var data = AcceleratorModules.get(server);
            var module = data.at(pos);
            if (module != null && dev.temporal.rules.ModuleSettings.isProtector(module.tier())) {
                data.remove(pos);
                ModuleInteractions.broadcast(server);
            }
            AccelerationProtection.invalidate(server);
        }
    }
    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server && !isRemoved() && server.hasChunkAt(worldPosition)
                && server.getBlockEntity(worldPosition) == this
                && server.getBlockState(worldPosition).is(ModContent.PROTECTOR_BLOCK.get())) {
            AccelerationProtection.invalidate(server);
            if (!ProtectorBlock.register(server, worldPosition, new UUID(0, 0))) {
                server.destroyBlock(worldPosition, false);
                net.minecraft.world.level.block.Block.popResource(server, worldPosition,
                        new net.minecraft.world.item.ItemStack(ModContent.PROTECTOR_ITEM.get()));
            }
        }
    }
}
