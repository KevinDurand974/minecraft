package dev.crackstick.mixin;

import dev.crackstick.client.DynamicLights;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every block, fluid, block entity and particle light read goes through here: add the dynamic light. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"), cancellable = true)
    private static void crackStick$addDynamicLight(LevelRenderer.BrightnessGetter brightness, BlockAndLightGetter level, BlockState state,
                                                   BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (!(level instanceof ClientLevel) && !(level instanceof RenderSectionRegion)) return;
        int coords = cir.getReturnValueI();
        int dynamic = DynamicLights.lightAt(pos);
        if (dynamic > LightCoordsUtil.block(coords)) cir.setReturnValue(LightCoordsUtil.withBlock(coords, dynamic));
    }
}
