package dev.crackstick.content;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A crack stick stuck flat against a face of a neighbouring block: the floor, a wall or the ceiling.
 * {@link #FACING} points away from the supporting block. On the floor and the ceiling the stick lies
 * along {@link #AXIS}; on a wall it stands vertically. No collision, waterloggable.
 */
public class CrackStickBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<CrackStickBlock> CODEC = simpleCodec(CrackStickBlock::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape FLOOR_Z = Block.box(7, 0, 2, 9, 2, 14);
    private static final VoxelShape FLOOR_X = Block.box(2, 0, 7, 14, 2, 9);
    private static final VoxelShape CEILING_Z = Block.box(7, 14, 2, 9, 16, 14);
    private static final VoxelShape CEILING_X = Block.box(2, 14, 7, 14, 16, 9);
    private static final Map<Direction, VoxelShape> WALL = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(7, 2, 14, 9, 14, 16),
            Direction.SOUTH, Block.box(7, 2, 0, 9, 14, 2),
            Direction.EAST, Block.box(0, 2, 7, 2, 14, 9),
            Direction.WEST, Block.box(14, 2, 7, 16, 14, 9)));

    public CrackStickBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(AXIS, Direction.Axis.Z)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    /**
     * The state of a stick stuck on the {@code face} side of the block next to {@code pos},
     * lying along {@code axis} when on the floor or ceiling, waterlogged in a water source.
     */
    public BlockState attachedState(LevelReader level, BlockPos pos, Direction face, Direction.Axis axis) {
        FluidState fluid = level.getFluidState(pos);
        return defaultBlockState()
                .setValue(FACING, face)
                .setValue(AXIS, axis.isHorizontal() ? axis : Direction.Axis.Z)
                .setValue(WATERLOGGED, fluid.is(Fluids.WATER) && fluid.isSource());
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return attachedState(context.getLevel(), context.getClickedPos(), context.getClickedFace(),
                context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        return switch (state.getValue(FACING)) {
            case UP -> alongX ? FLOOR_X : FLOOR_Z;
            case DOWN -> alongX ? CEILING_X : CEILING_Z;
            default -> WALL.get(state.getValue(FACING));
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face, SupportType.CENTER);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (directionToNeighbour == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean quarterTurn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        Direction.Axis axis = state.getValue(AXIS);
        if (quarterTurn) axis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(AXIS, axis);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AXIS, WATERLOGGED);
    }
}
