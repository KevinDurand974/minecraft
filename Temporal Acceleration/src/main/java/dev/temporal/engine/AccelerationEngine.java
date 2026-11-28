package dev.temporal.engine;

import dev.temporal.config.ServerConfig;
import dev.temporal.content.ModuleWorld;
import dev.temporal.rules.TickWork;
import dev.temporal.rules.TimedAcceleration;
import dev.temporal.network.TargetLabels;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Main-server-thread only. No chunk loading, scheduled ticks, entity ticks or client simulation.
 * Saved face modules supply sources; one centralized pass then deduplicates the targets.
 */
public final class AccelerationEngine {
    // Frame values only contain positions, numbers and collections, never the weak key's level.
    private static final Map<ServerLevel, Frame> FRAMES = new WeakHashMap<>();

    private AccelerationEngine() {}

    public static Component useReservoir(ServerLevel level, BlockPos pos, ServerPlayer player, boolean creative) {
        if (!ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()
                || (creative && !ServerConfig.CREATIVE_CLOCK_ENABLED.getAsBoolean())) {
            return Component.translatable("message.temporal.clock_ticker_disabled");
        }
        if (dev.temporal.content.AccelerationProtection.contains(level, pos)) {
            return Component.translatable("message.temporal.protected");
        }
        Frame frame = FRAMES.computeIfAbsent(level, ignored -> new Frame());
        if (frame.running || !level.tickRateManager().runsNormally()) {
            return Component.translatable("message.temporal.busy");
        }
        frame.reservoir.prune(level);
        LevelChunk chunk = tickingChunk(level, pos);
        if (chunk == null) {
            return Component.translatable("message.temporal.invalid_target");
        }
        ReservoirTargets.Target previous = frame.reservoir.get(pos);
        if (previous != null && (previous.payer(level) == null || !previous.valid(chunk, pos))) {
            frame.reservoir.remove(level, pos);
            previous = null;
        }
        if (previous != null && !previous.matches(player)) {
            return Component.translatable("message.temporal.owned");
        }
        BlockState state = chunk.getBlockState(pos);
        BlockEntity candidate = chunk.getBlockEntities().get(pos);
        boolean machine = ServerConfig.MACHINES.getAsBoolean() && state.getBlock() instanceof EntityBlock block
                && candidate != null && !candidate.isRemoved()
                && block.getTicker(level, state, candidate.getType()) != null;
        boolean crop = ServerConfig.CROPS.getAsBoolean() && state.getBlock() instanceof CropBlock;
        if ((!machine && !crop)
                || BlockBlacklist.current().contains(state)) {
            return Component.translatable("message.temporal.invalid_target");
        }
        if (previous == null && frame.reservoir.full()) {
            return Component.translatable("message.temporal.full");
        }
        int multiplier = ServerConfig.reservoirRange().nextMultiplier(previous == null ? 1 : previous.multiplier());
        if (previous != null && multiplier == previous.multiplier()) {
            return null; // At the ceiling: no speed change, no reset and no charge.
        }
        long now = level.getGameTime();
        TimedAcceleration effect = new TimedAcceleration(multiplier, now,
                ServerConfig.EFFECT_DURATION_SECONDS.getAsInt() * 20);
        var payment = new dev.temporal.rules.ClockPayment(effect, creative);
        if (!payment.replace(PlayerTimeReserve.account(player), previous == null ? null : previous.payment(), now,
                ServerConfig.CAPACITY_TICKS.getAsInt())) {
            return Component.translatable("message.temporal.insufficient");
        }
        frame.reservoir.activate(pos, player, chunk, effect, creative);
        sendLabels(level, frame);
        return null; // Successful speed is shown on the target, never in an action-bar message.
    }

    /** Admission inspects an already-loaded block, independently of simulation/freeze state.
     * Execution still goes through tickingChunk for both the controller and each target. */
    public static boolean canLink(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = dev.temporal.content.LinkAnchors.loaded(level, pos);
        if (chunk == null || BlockBlacklist.current().contains(chunk.getBlockState(pos))
                || dev.temporal.content.AccelerationProtection.contains(level, pos)) return false;
        BlockState state = chunk.getBlockState(pos);
        if (ServerConfig.CROPS.getAsBoolean() && state.getBlock() instanceof CropBlock) return true;
        BlockEntity entity = chunk.getBlockEntity(pos);
        return ServerConfig.MACHINES.getAsBoolean() && entity != null && !entity.isRemoved()
                && state.getBlock() instanceof EntityBlock block
                && block.getTicker(level, state, entity.getType()) != null;
    }

    private static void removeOwner(ServerPlayer player) {
        FRAMES.forEach((level, frame) -> {
            frame.reservoir.removeOwner(level, player);
            sendLabels(level, frame);
        });
    }

    private static void sendLabels(ServerLevel level, Frame frame) {
        PacketDistributor.sendToPlayersInDimension(level, new TargetLabels(level.dimension(), frame.reservoir.labels()));
    }

    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
            Frame frame = FRAMES.get(level);
            if (frame != null) {
                PacketDistributor.sendToPlayer(player, new TargetLabels(level.dimension(), frame.reservoir.labels()));
            }
        }
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeOwner(player);
        }
    }

    public static void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeOwner(player);
        }
    }

    public static void playerCloned(PlayerEvent.Clone event) {
        // HIGH priority: refund the original account before NeoForge copies its attachment to the new player.
        if (event.getOriginal() instanceof ServerPlayer player) {
            removeOwner(player);
        }
    }

    public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Frame frame = FRAMES.get(level);
            if (frame != null) {
                var pos = event.getChunk().getPos();
                frame.reservoir.removeChunk(level, pos.x(), pos.z());
                sendLabels(level, frame);
            }
        }
    }

    public static void beginLevelTick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Frame frame = FRAMES.computeIfAbsent(level, ignored -> new Frame());
            if (!frame.running) {
                frame.sources.clear();
                if (!ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean() && frame.reservoir.clear(level)) {
                    sendLabels(level, frame);
                }
                if (level.tickRateManager().runsNormally()) {
                    frame.reservoir.prune(level);
                } else if (frame.reservoir.pruneOwners(level)) {
                    sendLabels(level, frame);
                }
            }
        }
    }

    public static void endLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Frame frame = FRAMES.get(level);
        if (frame == null || frame.running || !level.tickRateManager().runsNormally()) {
            return;
        }
        frame.running = true;
        try {
            // Still maintain saved hosts while disabled, but never enqueue their acceleration.
            for (var module : ModuleWorld.active(level)) {
                if (!ServerConfig.moduleEnabled(module.tier())) continue;
                if (tickingChunk(level, module.pos()) != null) {
                    var settings = module.effective();
                    if (settings.speedPercent() > 100) {
                        frame.sources.add(new Source(module.pos(), settings.area(), settings.speedPercent(),
                                () -> dev.temporal.content.AcceleratorModules.get(level).at(module.pos()) == module
                                        && tickingChunk(level, module.pos()) != null));
                    }
                }
            }
            for (var controller : dev.temporal.content.ControllerBlockEntity.loaded(level)) {
                if (tickingChunk(level, controller.getBlockPos()) == null) { controller.preparePower(false); continue; }
                List<Source> requested = new ArrayList<>();
                boolean enabled = ServerConfig.MAX_EXTRA_TICKS_PER_LEVEL.getAsInt() > 0 && ServerConfig.MAX_SCANNED_POSITIONS_PER_LEVEL.getAsInt() > 0
                        && ServerConfig.MAX_COMBINED_SPEED_PERCENT.getAsInt() > 100;
                for (int slot = 0; slot < controller.targetSlots(); slot++) {
                    if (!enabled || controller.speed(slot) <= 100 || controller.status(slot) != 1) continue;
                    int index = slot;
                    var link = dev.temporal.content.TargetLinkItem.link(controller.getItem(slot));
                    var guard = controller.activeGuard(index, link);
                    for (BlockPos pos : link.positions()) {
                        if (tickingChunk(level, pos) == null) continue;
                        requested.add(new Source(pos.immutable(), new dev.temporal.rules.ModuleArea(0, 0), () -> controller.speed(index),
                                () -> tickingChunk(level, controller.getBlockPos()) != null && guard.getAsBoolean()));
                    }
                }
                if (controller.preparePower(!requested.isEmpty())) frame.sources.addAll(requested);
            }
            run(level, frame);
        } finally {
            frame.running = false;
            frame.sources.clear();
            if (level.getGameTime() % 5 == 0) {
                sendLabels(level, frame);
            }
        }
    }

    private static void run(ServerLevel level, Frame frame) {
        int tickBudget = ServerConfig.MAX_EXTRA_TICKS_PER_LEVEL.getAsInt();
        int scanBudget = ServerConfig.MAX_SCANNED_POSITIONS_PER_LEVEL.getAsInt();
        int maxCombinedSpeedPercent = ServerConfig.MAX_COMBINED_SPEED_PERCENT.getAsInt();
        boolean machines = ServerConfig.MACHINES.getAsBoolean();
        boolean crops = ServerConfig.CROPS.getAsBoolean();
        if (tickBudget == 0 || scanBudget == 0 || (!machines && !crops)) {
            return;
        }
        var exclusions = BlockBlacklist.current();
        long volume = 0;
        for (Source source : frame.sources) {
            volume += source.volume();
        }
        List<BlockPos> paidPositions = frame.reservoir.positions(scanBudget);
        int scans = (int) Math.min(volume, scanBudget - paidPositions.size());
        long offset = volume == 0 ? 0 : frame.scanCursor % volume;
        int sourceIndex = 0;
        while (volume > 0 && offset >= frame.sources.get(sourceIndex).volume()) {
            offset -= frame.sources.get(sourceIndex++).volume();
        }
        Map<BlockPos, List<Source>> targets = new HashMap<>();
        for (BlockPos pos : paidPositions) targets.put(pos, new ArrayList<>());
        for (int i = 0; i < scans; i++) {
            Source source = frame.sources.get(sourceIndex);
            BlockPos pos = source.position(offset);
            LevelChunk chunk = tickingChunk(level, pos);
            if (chunk != null && source.active().getAsBoolean()) {
                BlockState state = chunk.getBlockState(pos);
                if (!exclusions.contains(state)
                        && ((machines && state.hasBlockEntity()) || (crops && state.getBlock() instanceof CropBlock))) {
                    targets.computeIfAbsent(pos, ignored -> new ArrayList<>()).add(source);
                }
            }
            if (++offset == source.volume()) {
                offset = 0;
                sourceIndex = (sourceIndex + 1) % frame.sources.size();
            }
        }
        frame.scanCursor = TickWork.advanceCursor(frame.scanCursor, scans, volume);

        // Rotate processing order so a tight global execution budget does not always favor one position.
        List<Map.Entry<BlockPos, List<Source>>> ordered = new ArrayList<>(targets.entrySet());
        int size = ordered.size();
        if (size == 0) {
            return;
        }
        int start = (int) Math.floorMod(frame.targetCursor++, (long) size);
        int randomTickSpeed = level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        for (int i = 0; i < size && tickBudget > 0; i++) {
            var target = ordered.get((start + i) % size);
            BlockPos pos = target.getKey();
            LevelChunk chunk = tickingChunk(level, pos);
            if (chunk == null) {
                frame.reservoir.remove(level, pos);
                continue;
            }
            ReservoirTargets.Target paid = frame.reservoir.get(pos);
            if (paid != null && !paid.valid(chunk, pos)) {
                frame.reservoir.remove(level, pos);
                paid = null;
            }
            ServerPlayer payer = paid == null ? null : paid.payer(level);
            int paidSpeed = payer == null ? 100 : paid.speedPercent();
            java.util.function.IntSupplier speed = () -> Math.max(paidSpeed,
                    combinedSpeed(target.getValue(), maxCombinedSpeedPercent));
            BlockState state = chunk.getBlockState(pos);
            if (exclusions.contains(state) || dev.temporal.content.AccelerationProtection.contains(level, pos)) {
                continue;
            }
            if (machines && state.hasBlockEntity()) {
                BlockEntity entity = chunk.getBlockEntities().get(pos);
                if (entity != null && !entity.isRemoved()) {
                    int performed = tickMachine(level, pos, state, entity, entity.getType(), tickBudget, speed);
                    tickBudget -= performed;
                }
            }
            if (crops && state.getBlock() instanceof CropBlock && state.isRandomlyTicking()) {
                double sample = level.getRandom().nextDouble();
                int initialBudget = tickBudget;
                int calls = TickWork.randomTickCalls(speed.getAsInt(), randomTickSpeed, sample, tickBudget);
                for (int call = 0; call < calls; call++) {
                    if (call >= TickWork.randomTickCalls(speed.getAsInt(), randomTickSpeed, sample, initialBudget)) break;
                    LevelChunk currentChunk = tickingChunk(level, pos);
                    if (currentChunk == null) {
                        break;
                    }
                    BlockState currentState = currentChunk.getBlockState(pos);
                    // Growing changes AGE, not block identity. Continue with the fresh state until mature.
                    if (currentState.getBlock() != state.getBlock() || !currentState.isRandomlyTicking()) {
                        break;
                    }
                    if (dev.temporal.content.AccelerationProtection.contains(level, pos)) break;
                    currentState.randomTick(level, pos, level.getRandom());
                    tickBudget--;
                }
            }
        }
    }

    /** Non-loading access, matching vanilla block-entity simulation gates rather than entity range. */
    static LevelChunk tickingChunk(ServerLevel level, BlockPos pos) {
        if (!level.tickRateManager().runsNormally() || !level.isInValidBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos) || !level.shouldTickBlocksAt(pos)
                || !level.areEntitiesLoaded(ChunkPos.pack(pos))) {
            return null;
        }
        var access = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
        return access instanceof LevelChunk chunk
                && chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING) ? chunk : null;
    }

    @SuppressWarnings("unchecked") // BlockEntity#getType() erases T; caller passes that exact entity's type.
    private static <T extends BlockEntity> int tickMachine(
            ServerLevel level, BlockPos pos, BlockState state, BlockEntity entity,
            BlockEntityType<T> type, int budget, java.util.function.IntSupplier speed) {
        int performed = 0;
        int calls = TickWork.machineTickCalls(speed.getAsInt(), budget, level.getGameTime());
        for (int i = 0; i < calls; i++) {
            if (i >= TickWork.machineTickCalls(speed.getAsInt(), budget, level.getGameTime())) break;
            LevelChunk chunk = tickingChunk(level, pos);
            if (entity.isRemoved() || chunk == null || entity.getLevel() != level
                    || chunk.getBlockEntities().get(pos) != entity) {
                break;
            }
            BlockState currentState = chunk.getBlockState(pos);
            if (currentState.getBlock() != state.getBlock() || !type.isValid(currentState)
                    || !(currentState.getBlock() instanceof EntityBlock block)) {
                break;
            }
            // Properties (e.g. LIT) may change; resolve the ticker for the current state on each call.
            BlockEntityTicker<T> ticker = block.getTicker(level, currentState, type);
            if (ticker == null) {
                break;
            }
            if (dev.temporal.content.AccelerationProtection.contains(level, pos)) break;
            ticker.tick(level, pos, currentState, (T) entity);
            performed++;
        }
        return performed;
    }

    private static final class Frame {
        final List<Source> sources = new ArrayList<>();
        final ReservoirTargets reservoir = new ReservoirTargets();
        long scanCursor;
        long targetCursor;
        boolean running;
    }

    private static int combinedSpeed(List<Source> sources, int ceiling) {
        int speed = 0;
        for (Source source : sources) if (source.active().getAsBoolean()) {
            int current = source.speedPercent().getAsInt();
            if (current > 100) speed = TickWork.addSpeedPercent(speed, current, ceiling);
        }
        return Math.max(100, speed);
    }

    private record Source(BlockPos origin, dev.temporal.rules.ModuleArea area, java.util.function.IntSupplier speedPercent,
            java.util.function.BooleanSupplier active) {
        Source(BlockPos origin, dev.temporal.rules.ModuleArea area, int speedPercent,
                java.util.function.BooleanSupplier active) {
            this(origin, area, () -> speedPercent, active);
        }
        long volume() { return area.volume(); }

        BlockPos position(long index) {
            var offset = area.offset(index);
            return origin.offset(offset.x(), offset.y(), offset.z());
        }
    }
}
