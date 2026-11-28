package dev.temporal.content;

import dev.temporal.rules.ModuleSettings;
import dev.temporal.rules.ChunkAreaIndex;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Bounded, dimension-local protection index. Cached values never retain the level. */
public final class AccelerationProtection {
    private static final Map<ServerLevel, Cache> CACHES = new WeakHashMap<>();
    private static final class Cache {
        long tick = Long.MIN_VALUE;
        long revision = Long.MIN_VALUE;
        final ChunkAreaIndex<AcceleratorModules.Module> areas = new ChunkAreaIndex<>();
    }
    private AccelerationProtection() {}

    public static void invalidate(ServerLevel level) { CACHES.remove(level); }
    public static void chunkLoaded(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) invalidate(level);
    }
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) invalidate(level);
    }

    private static boolean valid(ServerLevel level, AcceleratorModules.Module module) {
        var pos = module.pos();
        var current = AcceleratorModules.get(level).at(pos);
        if (current == null || !current.id().equals(module.id())) return false;
        var access = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
        return access instanceof LevelChunk chunk
                && module.host().equals(BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos).getBlock()));
    }

    public static boolean contains(ServerLevel level, BlockPos pos) {
        var data = AcceleratorModules.get(level);
        var cache = CACHES.computeIfAbsent(level, ignored -> new Cache());
        if (cache.tick != level.getGameTime() || cache.revision != data.revision()) {
            cache.areas.clear();
            for (var module : data.modules()) {
                if (!ModuleSettings.blocksAcceleration(module.tier()) || !valid(level, module)) continue;
                cache.areas.add(module.pos().getX(), module.pos().getZ(),
                        module.effective().horizontalRadius(), module);
            }
            cache.tick = level.getGameTime();
            cache.revision = data.revision();
        }
        // Chunk buckets are a broad phase only; exact bounds and live hosts are checked for every match.
        for (var source : cache.areas.candidates(pos.getX(), pos.getZ())) {
            var settings = source.effective();
            long dx = Math.abs((long) pos.getX() - source.pos().getX());
            long dy = Math.abs((long) pos.getY() - source.pos().getY());
            long dz = Math.abs((long) pos.getZ() - source.pos().getZ());
            if (dx <= settings.horizontalRadius() && dz <= settings.horizontalRadius()
                    && dy <= settings.verticalRadius() && valid(level, source)) return true;
        }
        return false;
    }
}
