package dev.temporal.network;

import dev.temporal.TemporalMod;
import dev.temporal.rules.AccelerationRange;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Bounded, server-authoritative world labels; contains no player's private time balance. */
public record TargetLabels(ResourceKey<Level> dimension, List<Entry> entries) implements CustomPacketPayload {
    public static final Type<TargetLabels> TYPE = new Type<>(Identifier.fromNamespaceAndPath(TemporalMod.ID, "target_labels"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TargetLabels> CODEC =
            CustomPacketPayload.codec(TargetLabels::write, TargetLabels::read);

    public TargetLabels {
        entries = List.copyOf(entries);
        if (entries.size() > 256) throw new IllegalArgumentException("Too many target labels");
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("5").playToClient(TYPE, CODEC);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeResourceKey(dimension);
        buffer.writeVarInt(entries.size());
        for (Entry entry : entries) {
            buffer.writeBlockPos(entry.pos());
            buffer.writeVarInt(entry.multiplier());
            buffer.writeLong(entry.expiresAt());
        }
    }

    private static TargetLabels read(RegistryFriendlyByteBuf buffer) {
        ResourceKey<Level> dimension = buffer.readResourceKey(Registries.DIMENSION);
        int size = buffer.readVarInt();
        if (size < 0 || size > 256) throw new DecoderException("Invalid target label count");
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            BlockPos pos = buffer.readBlockPos();
            int multiplier = buffer.readVarInt();
            if (!AccelerationRange.isAllowedMultiplier(multiplier)) {
                throw new DecoderException("Invalid target label multiplier");
            }
            entries.add(new Entry(pos, multiplier, buffer.readLong()));
        }
        return new TargetLabels(dimension, entries);
    }

    @Override
    public Type<TargetLabels> type() {
        return TYPE;
    }

    public record Entry(BlockPos pos, int multiplier, long expiresAt) {}
}
