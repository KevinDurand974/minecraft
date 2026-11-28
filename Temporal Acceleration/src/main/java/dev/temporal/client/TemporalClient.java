package dev.temporal.client;

import dev.temporal.TemporalMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Separate distribution-gated entry point: no Minecraft client classes are loaded on a dedicated server. */
@Mod(value = TemporalMod.ID, dist = Dist.CLIENT)
public final class TemporalClient {
    public TemporalClient(IEventBus modBus) {
        modBus.addListener(TargetLabelRenderer::registerHandlers);
        modBus.addListener(ModuleRenderer::registerHandlers);
        modBus.addListener((net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent event) ->
                event.register(dev.temporal.network.ControllerPackets.Ack.TYPE, (ack, context) -> context.enqueueWork(() -> {
                    var minecraft = net.minecraft.client.Minecraft.getInstance();
                    if (minecraft.screen instanceof ControllerScreen screen) screen.acknowledge(ack);
                })));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                {
                    event.register(dev.temporal.content.ModContent.CONTROLLER_MENU.get(), ControllerScreen::new);
                    event.register(dev.temporal.content.ModContent.GENERATOR_MENU.get(), FuelGeneratorScreen::new);
                });
        NeoForge.EVENT_BUS.addListener(AuraRenderer::tick);
        NeoForge.EVENT_BUS.addListener(ModuleRenderer::extract);
        NeoForge.EVENT_BUS.addListener(ModuleRenderer::submit);
        NeoForge.EVENT_BUS.addListener(ModuleRenderer::unload);
        NeoForge.EVENT_BUS.addListener(TargetLabelRenderer::extract);
        NeoForge.EVENT_BUS.addListener(TargetLabelRenderer::submit);
        NeoForge.EVENT_BUS.addListener(TargetLabelRenderer::unload);
    }
}
