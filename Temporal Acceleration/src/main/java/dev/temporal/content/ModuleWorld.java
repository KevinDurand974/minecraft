package dev.temporal.content;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.temporal.network.ModulePackets;

public final class ModuleWorld {
    private ModuleWorld() {}

    public static List<AcceleratorModules.Module> active(ServerLevel level) {
        var data = AcceleratorModules.get(level);
        List<AcceleratorModules.Module> active = new ArrayList<>();
        boolean changed = false;
        for (var module : data.modules()) {
            var pos = module.pos();
            // A missing chunk is not a destroyed host: never load it, and never delete its saved module.
            if (!level.isInValidBounds(pos)) continue;
            var access = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
            if (!(access instanceof LevelChunk chunk)) continue;
            if (!module.host().equals(BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos).getBlock()))) {
                data.remove(pos);
                Block.popResource(level, pos, new ItemStack(ModContent.moduleItem(module.tier())));
                changed = true;
                continue;
            }
            active.add(module);
        }
        if (changed || level.getGameTime() % 20 == 0) ModuleInteractions.broadcast(level);
        return active;
    }

    public static void drops(BlockDropsEvent event) {
        var module = AcceleratorModules.get(event.getLevel()).remove(event.getPos());
        if (module != null) {
            // Zone blocks already have their own tool-sensitive block loot table.
            if (!event.isCanceled() && !dev.temporal.rules.ModuleSettings.isProtector(module.tier())) {
                event.getDrops().add(new ItemEntity(event.getLevel(), event.getPos().getX() + 0.5,
                        event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5,
                        new ItemStack(ModContent.moduleItem(module.tier()))));
            }
            ModuleInteractions.broadcast(event.getLevel());
        }
    }

    /** An attached host is locked against piston movement until its owner removes the module. */
    public static void piston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var resolver = event.getStructureHelper();
        if (resolver != null && resolver.resolve()) {
            var data = AcceleratorModules.get(level);
            if (resolver.getToPush().stream().anyMatch(pos -> data.at(pos) != null)
                    || resolver.getToDestroy().stream().anyMatch(pos -> data.at(pos) != null)) event.setCanceled(true);
        }
    }

    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) { send(event); }
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { send(event); }
    private static void send(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
            PacketDistributor.sendToPlayer(player, new ModulePackets.Snapshot(level.dimension(),
                    ModuleInteractions.snapshot(level)));
        }
    }
}
