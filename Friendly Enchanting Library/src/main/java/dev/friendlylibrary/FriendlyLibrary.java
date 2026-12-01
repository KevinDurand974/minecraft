package dev.friendlylibrary;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(FriendlyLibrary.ID)
public class FriendlyLibrary {
    public static final String ID = "friendly_enchanting_library";

    public FriendlyLibrary(IEventBus modBus) {
        dev.friendlylibrary.content.ModContent.register(modBus);
        modBus.addListener(dev.friendlylibrary.network.LibraryPackets::register);
    }
}
