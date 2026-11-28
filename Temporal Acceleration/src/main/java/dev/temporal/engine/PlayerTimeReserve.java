package dev.temporal.engine;

import dev.temporal.config.ServerConfig;
import dev.temporal.content.ModContent;
import dev.temporal.rules.TimeAccount;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The reservoir item is an access tool, never the source of truth for money/time. */
public final class PlayerTimeReserve {
    private PlayerTimeReserve() {}

    public static TimeAccount account(Player player) {
        return player.getData(ModContent.TIME_ACCOUNT);
    }

    public static int stored(Player player) {
        return account(player).stored();
    }

    public static boolean hasReservoir(Player player) {
        return hasClock(player, false);
    }

    public static boolean hasClock(Player player, boolean creative) {
        var item = creative ? ModContent.CREATIVE_CLOCK_TICKER : ModContent.CLOCK_TICKER;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return true;
            }
        }
        return player.getOffhandItem().is(item);
    }

    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()) {
            account(player).initialize(ServerConfig.INITIAL_BALANCE_TICKS.getAsInt(),
                    ServerConfig.CAPACITY_TICKS.getAsInt());
        }
    }

    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level
                && level.tickRateManager().runsNormally()) {
            boolean eligible = ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()
                    && player.isAlive() && !player.isSpectator() && hasReservoir(player);
            account(player).tick(eligible, ServerConfig.ACCUMULATION_PER_SECOND.getAsInt(),
                    ServerConfig.CAPACITY_TICKS.getAsInt());
        }
    }

    /** Registered at LOWEST priority, after acceleration: one balance update per player per level tick. */
    public static void syncLevel(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (account(player).takeDirty()) {
                    player.syncData(ModContent.TIME_ACCOUNT);
                }
            }
        }
    }
}
