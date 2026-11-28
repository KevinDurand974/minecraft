package dev.forgingtier;

import dev.forgingtier.anvil.AnvilUpgrades;
import dev.forgingtier.config.ForgingConfig;
import com.mojang.serialization.MapCodec;
import dev.forgingtier.content.CompatBlockActiveCondition;
import dev.forgingtier.content.ModContent;
import dev.forgingtier.tier.TierDefinition;
import dev.forgingtier.tier.UpgradeTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Forging Tier: upgrade tools and weapons to a higher material tier in an anvil. */
@Mod(ForgingTier.ID)
public final class ForgingTier {
    public static final String ID = "forgingtier";

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ID);

    static {
        CONDITIONS.register("compat_block_active", () -> CompatBlockActiveCondition.CODEC);
    }

    public ForgingTier(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        CONDITIONS.register(modBus);
        // Same codec both ways: tier files are synced so clients (and JEI) see the server's tiers.
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(TierDefinition.REGISTRY_KEY, TierDefinition.CODEC, TierDefinition.CODEC));
        modBus.addListener((ModConfigEvent.Loading event) -> UpgradeTable.invalidate());
        modBus.addListener((ModConfigEvent.Reloading event) -> UpgradeTable.invalidate());

        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> UpgradeTable.invalidate());
        NeoForge.EVENT_BUS.addListener(AnvilUpgrades::onAnvilUpdate);
        // Resolve once at startup so the log shows which tiers are active in this pack.
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> UpgradeTable.get(event.getServer().registryAccess()));

        container.registerConfig(ModConfig.Type.SERVER, ForgingConfig.SPEC);
    }
}
