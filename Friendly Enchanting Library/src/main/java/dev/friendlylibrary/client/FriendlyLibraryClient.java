package dev.friendlylibrary.client;

import dev.friendlylibrary.FriendlyLibrary;
import dev.friendlylibrary.content.LibraryMenu;
import dev.friendlylibrary.content.ModContent;
import dev.friendlylibrary.network.LibraryPackets;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** Distribution-gated entry point: no client classes are loaded on a dedicated server. */
@Mod(value = FriendlyLibrary.ID, dist = Dist.CLIENT)
public final class FriendlyLibraryClient {
    public FriendlyLibraryClient(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.LIBRARY_ENTITY.get(), LibraryRenderer::new));
        modBus.addListener((ModelEvent.RegisterStandalone event) -> event.register(LibraryRenderer.SHELF_KEY, LibraryRenderer.SHELF_UNBAKED));
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.LIBRARY_MENU.get(), LibraryScreen::new));
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(LibraryPackets.Sync.TYPE, (sync, context) -> context.enqueueWork(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null && player.containerMenu instanceof LibraryMenu menu && menu.containerId == sync.menuId())
                        menu.applySync(sync);
                })));
    }
}
