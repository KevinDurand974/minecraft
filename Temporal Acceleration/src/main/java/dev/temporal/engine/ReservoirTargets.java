package dev.temporal.engine;

import dev.temporal.config.ServerConfig;
import dev.temporal.rules.TimedAcceleration;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** Session-only prepaid targets. Values never strongly retain a level or a player. */
final class ReservoirTargets {
    private static final int MAX_TARGETS = 256;
    private final Map<BlockPos, Target> targets = new HashMap<>();
    private long cursor;

    Target get(BlockPos pos) {
        return targets.get(pos);
    }

    void remove(ServerLevel level, BlockPos pos) {
        Target removed = targets.remove(pos);
        if (removed != null) {
            refund(level, removed, null);
        }
    }

    private void refund(ServerLevel level, Target target, ServerPlayer ownerOverride) {
        if (target.creative()) return;
        ServerPlayer player = ownerOverride != null ? ownerOverride
                : level.getServer().getPlayerList().getPlayer(target.owner());
        if (player != null) {
            PlayerTimeReserve.account(player).refund(target.payment().refund(level.getGameTime()),
                    ServerConfig.CAPACITY_TICKS.getAsInt());
        }
    }

    boolean clear(ServerLevel level) {
        boolean changed = !targets.isEmpty();
        for (BlockPos pos : new ArrayList<>(targets.keySet())) remove(level, pos);
        return changed;
    }

    boolean full() {
        return targets.size() >= MAX_TARGETS;
    }

    void activate(BlockPos pos, ServerPlayer player, LevelChunk chunk, TimedAcceleration effect, boolean creative) {
        targets.put(pos.immutable(), new Target(player.getUUID(), chunk.getBlockState(pos).getBlock(),
                new WeakReference<>(chunk.getBlockEntities().get(pos)), effect, creative));
    }

    void removeOwner(ServerLevel level, ServerPlayer player) {
        Iterator<Target> iterator = targets.values().iterator();
        while (iterator.hasNext()) {
            Target target = iterator.next();
            if (target.owner().equals(player.getUUID())) {
                iterator.remove();
                refund(level, target, player);
            }
        }
    }

    void removeChunk(ServerLevel level, int x, int z) {
        for (BlockPos pos : new ArrayList<>(targets.keySet())) {
            if ((pos.getX() >> 4) == x && (pos.getZ() >> 4) == z) {
                remove(level, pos);
            }
        }
    }

    /** Owner lifecycle still runs while simulation is frozen; never checks ticking chunks here. */
    boolean pruneOwners(ServerLevel level) {
        int previousSize = targets.size();
        for (BlockPos pos : new ArrayList<>(targets.keySet())) {
            if (targets.get(pos).payer(level) == null) {
                remove(level, pos);
            }
        }
        return targets.size() != previousSize;
    }

    void prune(ServerLevel level) {
        // Cleanup and refunds do not depend on the execution/scan budgets.
        for (BlockPos pos : new ArrayList<>(targets.keySet())) {
            Target target = targets.get(pos);
            LevelChunk chunk = AccelerationEngine.tickingChunk(level, pos);
            if (target.effect().remainingTicks(level.getGameTime()) == 0 || target.payer(level) == null
                    || chunk == null || !target.valid(chunk, pos)
                    || dev.temporal.content.AccelerationProtection.contains(level, pos)) {
                remove(level, pos);
            }
        }
    }

    List<BlockPos> positions(int budget) {
        List<BlockPos> all = new ArrayList<>(targets.keySet());
        List<BlockPos> selected = new ArrayList<>();
        if (!all.isEmpty()) {
            int start = (int) Math.floorMod(cursor++, (long) all.size());
            for (int i = 0; i < Math.min(budget, all.size()); i++) {
                selected.add(all.get((start + i) % all.size()));
            }
        }
        return selected;
    }

    List<dev.temporal.network.TargetLabels.Entry> labels() {
        return targets.entrySet().stream().map(entry -> new dev.temporal.network.TargetLabels.Entry(
                entry.getKey(), entry.getValue().effect().multiplier(),
                entry.getValue().effect().startedAt() + entry.getValue().effect().durationTicks())).toList();
    }

    record Target(UUID owner, Block block, WeakReference<BlockEntity> entity, TimedAcceleration effect, boolean creative) {
        dev.temporal.rules.ClockPayment payment() {
            return new dev.temporal.rules.ClockPayment(effect, creative);
        }

        boolean matches(ServerPlayer player) {
            return owner.equals(player.getUUID());
        }

        ServerPlayer payer(ServerLevel level) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
            if (player == null || player.level() != level || player.isSpectator() || !player.isAlive()
                    || !ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()
                    || (creative && !ServerConfig.CREATIVE_CLOCK_ENABLED.getAsBoolean())
                    || !PlayerTimeReserve.hasClock(player, creative)) {
                return null;
            }
            // The cost is already paid; an empty remaining account must not cancel this effect.
            return player;
        }

        boolean valid(LevelChunk chunk, BlockPos pos) {
            if (chunk.getBlockState(pos).getBlock() != block) {
                return false;
            }
            if (chunk.getBlockState(pos).hasBlockEntity()) {
                BlockEntity original = entity.get();
                return original != null && !original.isRemoved() && chunk.getBlockEntities().get(pos) == original;
            }
            return true;
        }

        int multiplier() {
            return effect.multiplier();
        }

        int speedPercent() {
            return effect.multiplier() * 100;
        }
    }
}
