package dev.crackstick.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A crack stick in flight. It falls under gravity and sticks to the first block face it hits
 * (floor, wall or ceiling), lying flat against it. A face that cannot hold it (a fence side, an
 * occupied spot) or an entity makes it bounce; after a few bounces it drops as an item.
 */
public class ThrownCrackStick extends ThrowableItemProjectile {
    /** Share of the speed kept on a bounce. */
    private static final double BOUNCE = 0.3;
    private static final int MAX_BOUNCES = 6;

    private int bounces;

    public ThrownCrackStick(EntityType<? extends ThrownCrackStick> type, Level level) {
        super(type, level);
    }

    public ThrownCrackStick(ServerLevel level, LivingEntity owner, ItemStack stack) {
        super(ModContent.THROWN_CRACK_STICK.get(), owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModContent.CRACK_STICK_ITEM.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        // No damage: it just falls off whatever it hit.
        setDeltaMovement(getDeltaMovement().multiply(-BOUNCE, 0.0, -BOUNCE));
        if (level() instanceof ServerLevel level) countBounce(level);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Direction face = hit.getDirection();
        BlockPos pos = hit.getBlockPos().relative(face);
        BlockState stuck = stuckState(level, pos, face);
        if (stuck != null) {
            level.setBlockAndUpdate(pos, stuck);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 1.6F);
            discard();
            return;
        }
        Vec3 normal = Vec3.atLowerCornerOf(face.getUnitVec3i());
        Vec3 velocity = getDeltaMovement();
        setDeltaMovement(velocity.subtract(normal.scale(2 * velocity.dot(normal))).scale(BOUNCE));
        setPos(hit.getLocation().add(normal.scale(0.05)));
        countBounce(level);
    }

    private void countBounce(ServerLevel level) {
        if (++bounces < MAX_BOUNCES) return;
        spawnAtLocation(level, getItem());
        discard();
    }

    private @Nullable BlockState stuckState(ServerLevel level, BlockPos pos, Direction face) {
        if (!(ModContent.CRACK_STICK_ITEM.get().getBlock() instanceof CrackStickBlock block)) return null;
        FluidState fluid = level.getFluidState(pos);
        if (!level.getBlockState(pos).canBeReplaced() || (!fluid.isEmpty() && !fluid.is(Fluids.WATER))) return null;
        Vec3 velocity = getDeltaMovement();
        Direction.Axis axis = Math.abs(velocity.x) > Math.abs(velocity.z) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState state = block.attachedState(level, pos, face, axis);
        return state.canSurvive(level, pos) ? state : null;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Bounces", bounces);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bounces = input.getIntOr("Bounces", 0);
    }
}
