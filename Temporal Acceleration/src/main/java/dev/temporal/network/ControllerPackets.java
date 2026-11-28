package dev.temporal.network;

import dev.temporal.TemporalMod;
import dev.temporal.content.ControllerMenu;
import dev.temporal.content.TargetLinkItem;
import dev.temporal.rules.ControllerRules;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ControllerPackets {
    public record Edit(int menuId, int slot, UUID expectedLink, int speed, int sequence) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(Identifier.fromNamespaceAndPath(TemporalMod.ID, "controller_edit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = CustomPacketPayload.codec(
                (p, b) -> { b.writeVarInt(p.menuId()); b.writeVarInt(p.slot()); b.writeUUID(p.expectedLink()); b.writeVarInt(p.speed()); b.writeVarInt(p.sequence()); },
                b -> new Edit(b.readVarInt(), b.readVarInt(), b.readUUID(), b.readVarInt(), b.readVarInt()));
        @Override public Type<Edit> type() { return TYPE; }
    }
    /** Acknowledges an exact edit, including rejected speeds, only for the same open menu and link. */
    public record Ack(int menuId, int slot, UUID expectedLink, int sequence, int speed) implements CustomPacketPayload {
        public static final Type<Ack> TYPE = new Type<>(Identifier.fromNamespaceAndPath(TemporalMod.ID, "controller_ack"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ack> CODEC = CustomPacketPayload.codec(
                (p, b) -> { b.writeVarInt(p.menuId()); b.writeVarInt(p.slot()); b.writeUUID(p.expectedLink()); b.writeVarInt(p.sequence()); b.writeVarInt(p.speed()); },
                b -> new Ack(b.readVarInt(), b.readVarInt(), b.readUUID(), b.readVarInt(), b.readVarInt()));
        @Override public Type<Ack> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playToClient(Ack.TYPE, Ack.CODEC);
        registrar.playToServer(Edit.TYPE, Edit.CODEC, (request, context) -> context.enqueueWork(() -> {
            var player = context.player();
            if (!player.isAlive() || player.isSpectator() || !(player.containerMenu instanceof ControllerMenu menu)
                    || menu.containerId != request.menuId() || menu.controller == null || !menu.stillValid(player)
                    || !ControllerRules.validSlot(request.slot()) || request.slot() >= menu.controller.targetSlots()) return;
            var link = TargetLinkItem.link(menu.getSlot(request.slot()).getItem());
            if (link != null && link.incarnation().equals(request.expectedLink())) {
                if (request.speed() >= dev.temporal.rules.SpeedControl.MIN && request.speed() <= menu.controller.ceiling())
                    menu.controller.configure(request.slot(), request.speed());
                // Send native menu changes before the acknowledgement on the same ordered connection.
                menu.broadcastChanges();
                context.reply(new Ack(menu.containerId, request.slot(), request.expectedLink(), request.sequence(), menu.controller.speed(request.slot())));
            }
        }));
    }
    private ControllerPackets() {}
}
