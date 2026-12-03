package dev.crackstick.mixin;

import dev.crackstick.client.DynamicLights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entities (mobs, players, the held item in first person) near a crack stick are lit too. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
    private void crackStick$addDynamicLight(Entity entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        int dynamic = DynamicLights.lightAt(pos);
        if (dynamic > cir.getReturnValueI()) cir.setReturnValue(dynamic);
    }
}
