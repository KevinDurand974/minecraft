package dev.temporal.content;

import com.mojang.serialization.MapCodec;
import dev.temporal.rules.ModuleSettings;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stationary zone protector. Its controls share the dimension's persistent module store. */
public final class ProtectorBlock extends Block implements EntityBlock {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
    private static final double THICKNESS = 1.3;
    public static final MapCodec<ProtectorBlock> CODEC = simpleCodec(ProtectorBlock::new);
    public ProtectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }
    @Override protected void createBlockStateDefinition(
            net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProtectorBlockEntity(pos, state);
    }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(0, 0, 0, 16, THICKNESS, 16);
            case DOWN -> Block.box(0, 16-THICKNESS, 0, 16, 16, 16);
            case NORTH -> Block.box(0, 0, 16-THICKNESS, 16, 16, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 16, THICKNESS);
            case EAST -> Block.box(0, 0, 0, THICKNESS, 16, 16);
            case WEST -> Block.box(16-THICKNESS, 0, 0, 16, 16, 16);
        };
    }
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel server) {
            var data = AcceleratorModules.get(server);
            var existing = data.at(context.getClickedPos());
            boolean validHost = existing != null && existing.host().equals(BuiltInRegistries.BLOCK.getKey(
                    server.getBlockState(context.getClickedPos()).getBlock()));
            if (validHost || (existing == null && data.modules().size() >= AcceleratorModules.MAX_MODULES))
                return null; // Reject before BlockItem consumes anything, including in creative mode.
        }
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel server) {
            if (!register(server, pos, by == null ? new UUID(0, 0) : by.getUUID())) {
                // Same shared attachment cap: never leave a placed but nonfunctional protector.
                server.destroyBlock(pos, false, by);
                if (!(by instanceof net.minecraft.world.entity.player.Player player) || !player.hasInfiniteMaterials())
                    Block.popResource(server, pos, new ItemStack(ModContent.PROTECTOR_ITEM.get()));
            }
        }
    }
    static boolean register(ServerLevel level, BlockPos pos, UUID owner) {
        var data = AcceleratorModules.get(level);
        var existing = data.at(pos);
        if (existing != null) {
            if (ModuleSettings.isProtector(existing.tier())
                    && existing.host().equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()))) {
                if (existing.owner().equals(new UUID(0, 0)) && !owner.equals(new UUID(0, 0)))
                    data.update(new AcceleratorModules.Module(existing.id(), pos, existing.face(), existing.host(), owner,
                            existing.tier(), existing.horizontalRadius(), existing.verticalRadius(), 0));
                return true;
            }
            // A command or mod replaced an attached host without the normal drop callback.
            data.remove(pos);
            if (!ModuleSettings.isProtector(existing.tier()))
                Block.popResource(level, pos, new ItemStack(ModContent.moduleItem(existing.tier())));
        }
        boolean added = data.install(new AcceleratorModules.Module(UUID.randomUUID(), pos, level.getBlockState(pos).getValue(FACING),
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()), owner,
                ModuleSettings.PROTECTOR_TIER, 1, 1, 0));
        if (added) ModuleInteractions.broadcast(level);
        return added;
    }
}
