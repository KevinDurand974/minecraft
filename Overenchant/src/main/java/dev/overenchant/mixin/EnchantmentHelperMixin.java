package dev.overenchant.mixin;

import dev.overenchant.enchant.ExtraFortune;
import dev.overenchant.enchant.ExtraFortuneMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extra Fortune's wear penalty. Done in code rather than with a data-driven {@code item_damage}
 * effect because vanilla truncates the final value: x1.5 on 1 damage would stay 1. Here the
 * fractional part is rounded randomly, so the average wear is exactly x1.5. Runs after Unbreaking.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(method = "processDurabilityChange", at = @At("RETURN"), cancellable = true)
    private static void overenchant$extraFortuneWear(ServerLevel level, ItemStack stack, int damage,
                                                     CallbackInfoReturnable<Integer> cir) {
        int wear = cir.getReturnValueI();
        if (wear <= 0) {
            return;
        }
        int extraFortune = ExtraFortune.level(stack);
        if (extraFortune <= 0) {
            return;
        }
        double scaled = wear * ExtraFortuneMath.wearMultiplier(extraFortune);
        cir.setReturnValue(ExtraFortuneMath.randomRound(scaled, level.getRandom().nextFloat()));
    }
}
