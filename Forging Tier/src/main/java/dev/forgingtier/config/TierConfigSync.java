package dev.forgingtier.config;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.tier.TierConfig;
import dev.forgingtier.tier.UpgradeTable;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Loads {@code forgingtier-tiers.toml} on the server (start and {@code /reload}), regenerates it, and sends the
 * settings to players before tags and recipes, so JEI is built with them.
 */
public final class TierConfigSync {
    public record Payload(TierConfig config) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ForgingTier.ID, "tier_config"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                ByteBufCodecs.fromCodec(TierConfig.CODEC).map(Payload::new, Payload::config);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private TierConfigSync() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(ForgingTier.ID).versioned("1")
                .playToClient(Payload.TYPE, Payload.STREAM_CODEC, (payload, context) -> TierConfig.setCurrent(payload.config())));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> reload(event.getServer()));
        NeoForge.EVENT_BUS.addListener(TierConfigSync::onDatapackSync);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) reload(event.getPlayerList().getServer()); // /reload
        Payload payload = new Payload(TierConfig.current());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    /** Reads the file (keeping the previous settings if it is broken), rebuilds the table and regenerates the file. */
    private static void reload(MinecraftServer server) {
        TierConfigFile.read().ifPresent(file -> {
            TierConfig.setCurrent(file);
            TierConfigFile.write(file, UpgradeTable.get(server.registryAccess()));
        });
    }
}
