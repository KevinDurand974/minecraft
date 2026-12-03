package dev.crackstick.client;

import dev.crackstick.CrackStick;
import dev.crackstick.content.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Distribution-gated entry point: no client classes are loaded on a dedicated server. */
@Mod(value = CrackStick.ID, dist = Dist.CLIENT)
public final class CrackStickClient {
    public CrackStickClient(IEventBus modBus) {
        // Full-bright item sprite, so the flying stick glows.
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ModContent.THROWN_CRACK_STICK.get(), context -> new ThrownItemRenderer<>(context, 1.0F, true)));
        modBus.addListener((RegisterClientExtensionsEvent event) ->
                event.registerItem(new CrackStickItemExtensions(), ModContent.CRACK_STICK_ITEM.get()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DynamicLights.tick(Minecraft.getInstance()));
    }
}
