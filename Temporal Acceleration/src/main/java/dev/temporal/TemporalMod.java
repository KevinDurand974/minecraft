package dev.temporal;

import dev.temporal.config.ClientConfig;
import dev.temporal.config.ServerConfig;
import dev.temporal.content.ModContent;
import dev.temporal.engine.AccelerationEngine;
import dev.temporal.engine.PlayerTimeReserve;
import dev.temporal.content.TimeReservoirItem;
import dev.temporal.network.TargetLabels;
import dev.temporal.network.ModulePackets;
import dev.temporal.content.ModuleWorld;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** NeoForge entry point for temporal acceleration. */
@Mod(TemporalMod.ID)
public final class TemporalMod {
    public static final String ID = "temporal";

    public TemporalMod(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        modBus.addListener(TargetLabels::register);
        modBus.addListener(ModulePackets::register);
        modBus.addListener(dev.temporal.network.ControllerPackets::register);
        NeoForge.EVENT_BUS.addListener(dev.temporal.content.TargetLinkItem::tooltip);
        NeoForge.EVENT_BUS.addListener(ModuleWorld::loggedIn);
        NeoForge.EVENT_BUS.addListener(ModuleWorld::changedDimension);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, ModuleWorld::drops);
        NeoForge.EVENT_BUS.addListener(ModuleWorld::piston);
        NeoForge.EVENT_BUS.addListener(dev.temporal.content.AccelerationProtection::chunkLoaded);
        NeoForge.EVENT_BUS.addListener(dev.temporal.content.AccelerationProtection::chunkUnloaded);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::beginLevelTick);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::endLevelTick);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::playerLoggedIn);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::playerLoggedOut);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::playerChangedDimension);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AccelerationEngine::playerCloned);
        NeoForge.EVENT_BUS.addListener(AccelerationEngine::chunkUnloaded);
        NeoForge.EVENT_BUS.addListener(PlayerTimeReserve::loggedIn);
        NeoForge.EVENT_BUS.addListener(PlayerTimeReserve::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PlayerTimeReserve::syncLevel);
        NeoForge.EVENT_BUS.addListener(TimeReservoirItem::tooltip);
        NeoForge.EVENT_BUS.addListener(dev.temporal.content.ItemAvailability::tooltip);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC, ID + "-server.toml");
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, ID + "-client.toml");
    }
}
