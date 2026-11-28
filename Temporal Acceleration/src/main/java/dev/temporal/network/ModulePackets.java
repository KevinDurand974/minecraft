package dev.temporal.network;

import dev.temporal.TemporalMod;
import dev.temporal.content.AcceleratorModules.Module;
import dev.temporal.content.ModuleInteractions;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server snapshots and bounded edit requests; clients never choose tier, ownership, or attachment position. */
public final class ModulePackets {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TemporalMod.ID, name));
    }

    public record Snapshot(ResourceKey<Level> dimension, List<Module> modules) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = ModulePackets.type("modules");
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = CustomPacketPayload.codec(
                (p, b) -> {
                    b.writeResourceKey(p.dimension()); b.writeVarInt(p.modules().size());
                    p.modules().forEach(m -> writeModule(b, m));
                }, b -> {
                    var dimension = b.readResourceKey(Registries.DIMENSION);
                    int count = b.readVarInt();
                    if (count < 0 || count > 256) throw new DecoderException("Invalid module count");
                    List<Module> modules = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) modules.add(readModule(b));
                    return new Snapshot(dimension, modules);
                });
        public Snapshot {
            modules = List.copyOf(modules);
            if (modules.size() > 256) throw new IllegalArgumentException("Too many modules");
        }
        @Override public Type<Snapshot> type() { return TYPE; }
    }

    public record Editor(ResourceKey<Level> dimension, Module module, int maxHorizontalRadius, int maxVerticalRadius, int maxSpeed) implements CustomPacketPayload {
        public Editor {
            if (maxHorizontalRadius < 0 || maxHorizontalRadius > dev.temporal.rules.AccelerationLimits.MAX_BLOCK_RADIUS
                    || maxVerticalRadius < 0 || maxVerticalRadius > dev.temporal.rules.AccelerationLimits.MAX_BLOCK_RADIUS
                    || maxSpeed < dev.temporal.rules.ModuleSettings.minimumSpeed(module.tier())
                    || maxSpeed > dev.temporal.rules.AccelerationLimits.MAX_BLOCK_SPEED_PERCENT) {
                throw new IllegalArgumentException("Invalid module editor ceilings");
            }
        }
        public static final Type<Editor> TYPE = ModulePackets.type("module_editor");
        public static final StreamCodec<RegistryFriendlyByteBuf, Editor> CODEC = CustomPacketPayload.codec(
                (p, b) -> { b.writeResourceKey(p.dimension()); writeModule(b, p.module()); b.writeVarInt(p.maxHorizontalRadius()); b.writeVarInt(p.maxVerticalRadius()); b.writeVarInt(p.maxSpeed()); },
                b -> new Editor(b.readResourceKey(Registries.DIMENSION), readModule(b), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        @Override public Type<Editor> type() { return TYPE; }
    }

    public record Edit(BlockPos pos, UUID id, int horizontalRadius, int verticalRadius, int speedPercent, boolean remove) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = ModulePackets.type("module_edit");
        public static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = CustomPacketPayload.codec(
                (p, b) -> { b.writeBlockPos(p.pos()); b.writeUUID(p.id()); b.writeVarInt(p.horizontalRadius()); b.writeVarInt(p.verticalRadius()); b.writeVarInt(p.speedPercent()); b.writeBoolean(p.remove()); },
                b -> new Edit(b.readBlockPos(), b.readUUID(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()));
        @Override public Type<Edit> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("5");
        registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC);
        registrar.playToClient(Editor.TYPE, Editor.CODEC);
        registrar.playToServer(Edit.TYPE, Edit.CODEC,
                (payload, context) -> context.enqueueWork(() -> ModuleInteractions.configure(context.player(), payload)));
    }

    private static void writeModule(RegistryFriendlyByteBuf b, Module m) {
        b.writeUUID(m.id()); b.writeBlockPos(m.pos()); b.writeEnum(m.face()); b.writeUtf(m.host().toString());
        b.writeUUID(m.owner()); b.writeVarInt(m.tier()); b.writeVarInt(m.horizontalRadius()); b.writeVarInt(m.verticalRadius()); b.writeVarInt(m.speedPercent());
    }
    private static Module readModule(RegistryFriendlyByteBuf b) {
        return new Module(b.readUUID(), b.readBlockPos(), b.readEnum(Direction.class), Identifier.parse(b.readUtf()),
                b.readUUID(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }
    private ModulePackets() {}
}
