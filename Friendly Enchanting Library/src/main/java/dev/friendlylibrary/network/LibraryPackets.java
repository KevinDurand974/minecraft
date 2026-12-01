package dev.friendlylibrary.network;

import dev.friendlylibrary.FriendlyLibrary;
import dev.friendlylibrary.content.LibraryMenu;
import dev.friendlylibrary.content.LibraryStock;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class LibraryPackets {
    /** Client asks to raise or lower one enchantment of its open library menu. Never trusted: re-resolved server-side. */
    public record Adjust(int menuId, Identifier enchantment, boolean up) implements CustomPacketPayload {
        public static final Type<Adjust> TYPE = new Type<>(Identifier.fromNamespaceAndPath(FriendlyLibrary.ID, "library_adjust"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Adjust> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Adjust::menuId,
                Identifier.STREAM_CODEC, Adjust::enchantment,
                ByteBufCodecs.BOOL, Adjust::up,
                Adjust::new);
        @Override public Type<Adjust> type() { return TYPE; }
    }

    /** Server state of one library menu: live stock plus the click-ordered selection. */
    public record Sync(int menuId, LibraryStock stock, Map<Identifier, Integer> selection) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(Identifier.fromNamespaceAndPath(FriendlyLibrary.ID, "library_sync"));
        private static final StreamCodec<ByteBuf, Map<Identifier, Integer>> SELECTION_CODEC =
                ByteBufCodecs.<ByteBuf, Identifier, Integer, Map<Identifier, Integer>>map(LinkedHashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT);
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::menuId,
                LibraryStock.STREAM_CODEC, Sync::stock,
                SELECTION_CODEC, Sync::selection,
                Sync::new);

        public Sync {
            selection = Collections.unmodifiableMap(new LinkedHashMap<>(selection));
        }

        @Override public Type<Sync> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        // The client-side Sync handler is registered in client/FriendlyLibraryClient.
        registrar.playToClient(Sync.TYPE, Sync.CODEC);
        registrar.playToServer(Adjust.TYPE, Adjust.CODEC, (request, context) -> context.enqueueWork(() -> {
            var player = context.player();
            if (!player.isAlive() || player.isSpectator()) return;
            if (player.containerMenu instanceof LibraryMenu menu && menu.containerId == request.menuId() && menu.stillValid(player))
                menu.adjust(request.enchantment(), request.up());
        }));
    }

    private LibraryPackets() {}
}
