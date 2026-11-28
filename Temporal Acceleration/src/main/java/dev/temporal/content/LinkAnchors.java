package dev.temporal.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.temporal.TemporalMod;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Persistent target generations: putting back the same block must not revive an old link. */
public final class LinkAnchors extends SavedData {
    private static final int MAX_ANCHORS = 8192;
    public record Anchor(BlockPos pos, UUID id, Identifier block, Optional<UUID> machineId) {
        public static final Codec<Anchor> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Anchor::pos),
                UUIDUtil.CODEC.fieldOf("id").forGetter(Anchor::id),
                Identifier.CODEC.fieldOf("block").forGetter(Anchor::block),
                UUIDUtil.CODEC.optionalFieldOf("machine").forGetter(Anchor::machineId)
        ).apply(i, Anchor::new));
    }
    private static final Codec<LinkAnchors> CODEC = Anchor.CODEC.listOf(0, MAX_ANCHORS)
            .fieldOf("anchors").xmap(LinkAnchors::new, d -> List.copyOf(d.anchors.values())).codec();
    private static final SavedDataType<LinkAnchors> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(TemporalMod.ID, "link_anchors"), LinkAnchors::new, CODEC);
    private final Map<BlockPos, Anchor> anchors = new LinkedHashMap<>();

    public LinkAnchors() {}
    private LinkAnchors(List<Anchor> values) { values.forEach(a -> anchors.put(a.pos(), a)); }
    public static LinkAnchors get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    public Anchor bind(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = loaded(level, pos);
        if (chunk == null) return null;
        Anchor previous = anchors.get(pos);
        if (previous != null && matches(previous, chunk)) return previous;
        if (previous == null && anchors.size() >= MAX_ANCHORS) return null;
        var entity = chunk.getBlockEntity(pos);
        Optional<UUID> machineId = entity == null ? Optional.empty()
                : Optional.of(entity.getData(ModContent.LINK_IDENTITY));
        if (entity != null) entity.setChanged();
        Anchor anchor = new Anchor(pos.immutable(), UUID.randomUUID(),
                BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos).getBlock()), machineId);
        anchors.put(anchor.pos(), anchor);
        setDirty();
        return anchor;
    }

    public boolean valid(ServerLevel level, BlockPos pos, UUID id) {
        Anchor anchor = anchors.get(pos);
        if (anchor == null || !anchor.id().equals(id)) return false;
        LevelChunk chunk = loaded(level, pos);
        if (chunk == null) return false; // Suspended, not invalidated, while unloaded.
        if (!matches(anchor, chunk)) {
            invalidate(pos);
            return false;
        }
        return true;
    }

    private static boolean matches(Anchor anchor, LevelChunk chunk) {
        if (!anchor.block().equals(BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(anchor.pos()).getBlock()))) return false;
        // Resolve pending BE NBT in this already-loaded chunk, without loading another chunk.
        var entity = chunk.getBlockEntity(anchor.pos());
        return anchor.machineId().isEmpty() ? entity == null : entity != null && !entity.isRemoved()
                && anchor.machineId().get().equals(entity.getData(ModContent.LINK_IDENTITY));
    }

    public void invalidate(BlockPos pos) { if (anchors.remove(pos) != null) setDirty(); }

    public static LevelChunk loaded(ServerLevel level, BlockPos pos) {
        if (!level.isInValidBounds(pos)) return null;
        var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
        return chunk instanceof LevelChunk full ? full : null;
    }

    public static void drops(BlockDropsEvent event) { get(event.getLevel()).invalidate(event.getPos()); }
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) get(level).invalidate(event.getPos());
    }
    public static void neighbors(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        LinkAnchors data = get(level);
        Anchor anchor = data.anchors.get(event.getPos());
        if (anchor != null) {
            LevelChunk chunk = loaded(level, anchor.pos());
            if (chunk != null && !matches(anchor, chunk)) data.invalidate(anchor.pos());
        }
    }
}
