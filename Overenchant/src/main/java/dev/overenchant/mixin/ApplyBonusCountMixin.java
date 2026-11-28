package dev.overenchant.mixin;

import dev.overenchant.enchant.ExtraFortune;
import dev.overenchant.enchant.ExtraFortuneMath;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extra Fortune's drop bonus: scales the count produced by every Fortune-driven {@code apply_bonus}
 * loot function (ores, crops, glowstone...). Only active when the tool actually has Fortune, so
 * {@code limit_count} functions that follow still cap the result as in vanilla.
 */
@Mixin(ApplyBonusCount.class)
public abstract class ApplyBonusCountMixin {
    @Shadow
    @Final
    private Holder<Enchantment> enchantment;

    @Inject(method = "run", at = @At("RETURN"))
    private void overenchant$extraFortune(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        if (!this.enchantment.is(Enchantments.FORTUNE) || stack.isEmpty()) {
            return;
        }
        ItemInstance tool = context.getOptionalParameter(LootContextParams.TOOL);
        if (tool == null || ExtraFortune.levelOf(tool, Enchantments.FORTUNE) <= 0) {
            return;
        }
        int level = ExtraFortune.level(tool);
        if (level <= 0) {
            return;
        }
        double scaled = stack.getCount() * ExtraFortuneMath.dropMultiplier(level);
        int count = ExtraFortuneMath.randomRound(scaled, context.getRandom().nextFloat());
        stack.setCount(Math.min(count, stack.getMaxStackSize()));
    }
}
