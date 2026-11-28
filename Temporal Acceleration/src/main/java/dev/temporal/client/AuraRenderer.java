package dev.temporal.client;

import dev.temporal.config.ClientConfig;
import dev.temporal.config.ServerConfig;
import dev.temporal.rules.ModuleSettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Client-only cosmetic emission. Never scans an accelerated zone or forces the particle limiter. */
final class AuraRenderer {
    private static ClientLevel cachedLevel;
    private static long elapsed;
    private static long cursor;

    private AuraRenderer() {}

    static void tick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        if (level != cachedLevel) {
            cachedLevel = level;
            elapsed = cursor = 0;
        }
        if (level == null || minecraft.isPaused() || !level.tickRateManager().runsNormally()
                || !ClientConfig.PARTICLES.getAsBoolean()) return;
        if (++elapsed % AuraLayout.INTERVAL_TICKS != 0) return;
        Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
        List<Source> sources = new ArrayList<>();
        if (ServerConfig.MODULES_ENABLED.getAsBoolean()) {
            for (var module : ModuleRenderer.auraModules(level)) {
                if (module.speedPercent() > 100) {
                    add(level, camera, sources, module.pos(), ModuleSettings.color(module.tier()));
                }
            }
        }
        if (ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()) {
            for (var target : TargetLabelRenderer.auraTargets(level)) {
                if (target.expiresAt() > level.getGameTime()) {
                    add(level, camera, sources, target.pos(), 0x78E8F0);
                }
            }
        }
        if (sources.isEmpty()) return;
        int count = Math.min(sources.size(), AuraLayout.MAX_PARTICLES_PER_BURST / AuraLayout.PARTICLES_PER_SOURCE);
        int start = (int) Math.floorMod(cursor, (long) sources.size());
        for (int i = 0; i < count; i++) {
            Source source = sources.get((start + i) % sources.size());
            var particle = new DustParticleOptions(source.color() & 0xFFFFFF, 0.65F);
            for (int n = 0; n < AuraLayout.PARTICLES_PER_SOURCE; n++) {
                var point = AuraLayout.point(elapsed, source.pos().hashCode(), n);
                level.addParticle(particle, source.pos().getX() + point.x(), source.pos().getY() + point.y(),
                        source.pos().getZ() + point.z(), 0, 0.008, 0);
            }
        }
        cursor = (long) start + count;
    }

    private static void add(ClientLevel level, Vec3 camera, List<Source> sources, BlockPos pos, int color) {
        if (Vec3.atCenterOf(pos).distanceToSqr(camera) > AuraLayout.DISTANCE * AuraLayout.DISTANCE
                || level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, false) == null
                || level.getBlockState(pos).isAir()) return;
        sources.add(new Source(pos, color));
    }

    private record Source(BlockPos pos, int color) {}
}
