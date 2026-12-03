package dev.crackstick.content;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Right click on a block within reach: the stick is stuck on the clicked face, like a block.
 * Right click elsewhere with the stick in the main hand: hold to charge, release to throw it.
 */
public class CrackStickItem extends BlockItem {
    public static final int USE_DURATION = 72000;

    public CrackStickItem(CrackStickBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult placed = super.useOn(context);
        // Could not stick it there (not a solid face, occupied...): start charging a throw instead.
        return placed.consumesAction() ? placed : InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    /** The charge animation is custom (see the client extensions), so no vanilla one. */
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        if (!(entity instanceof Player player)) return false;
        float velocity = ThrowPower.velocity(getUseDuration(stack, entity) - remainingTime);
        if (velocity <= 0F) return false;
        if (level instanceof ServerLevel serverLevel) {
            ItemStack thrown = stack.consumeAndReturn(1, player);
            Projectile.spawnProjectileFromRotation(ThrownCrackStick::new, serverLevel, thrown, player, 0F, velocity, 1F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                    SoundSource.PLAYERS, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }
}
