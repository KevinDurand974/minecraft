package dev.crackstick.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crackstick.content.ThrowPower;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jspecify.annotations.Nullable;

/**
 * Charge animation. First person: the hand winds up, rising and pulling back over the shoulder as
 * the charge grows, and trembles slightly once fully charged. Third person: arm raised to throw.
 */
final class CrackStickItemExtensions implements IClientItemExtensions {
    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        boolean charging = entity.isUsingItem() && entity.getUsedItemHand() == hand && entity.getUseItemRemainingTicks() > 0;
        return charging ? HumanoidModel.ArmPose.THROW_TRIDENT : null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        boolean charging = player.isUsingItem() && player.getUseItemRemainingTicks() > 0
                && player.getItemInHand(player.getUsedItemHand()) == stack;
        if (!charging) return false;

        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float ticksHeld = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - partialTick + 1F);
        float charge = ThrowPower.charge(ticksHeld);

        // Vanilla resting hand position.
        poseStack.translate(side * 0.56F, -0.52F + equipProcess * -0.6F, -0.72F);
        // Wind up: up, outwards and back towards the shoulder, tip tilting backwards.
        poseStack.translate(side * 0.08F * charge, 0.22F * charge, 0.32F * charge);
        poseStack.mulPose(Axis.XP.rotationDegrees(35F * charge));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -12F * charge));
        if (charge >= 1F) {
            float tremble = Mth.sin(ticksHeld * 1.3F) * 0.004F;
            poseStack.translate(0F, tremble, 0F);
        }
        return true;
    }
}
