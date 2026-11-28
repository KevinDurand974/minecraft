package dev.metalmorph;

import dev.metalmorph.anvil.AnvilUpgrades;
import dev.metalmorph.config.MetalmorphConfig;
import dev.metalmorph.config.TierConfigSync;
import com.mojang.serialization.MapCodec;
import dev.metalmorph.content.CompatBlockActiveCondition;
import dev.metalmorph.content.ModContent;
import dev.metalmorph.tier.TierDefinition;
import dev.metalmorph.tier.UpgradeTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Metalmorph: upgrade tools and weapons to a higher material tier in an anvil. */
@Mod(Metalmorph.ID)
public final class Metalmorph {
    public static final String ID = "metalmorph";

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ID);

    static {
        CONDITIONS.register("compat_block_active", () -> CompatBlockActiveCondition.CODEC);
    }

    public Metalmorph(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        CONDITIONS.register(modBus);
        // Same codec both ways: tier files are synced so clients (and JEI) see the server's tiers.
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(TierDefinition.REGISTRY_KEY, TierDefinition.CODEC, TierDefinition.CODEC));
        modBus.addListener((ModConfigEvent.Loading event) -> UpgradeTable.invalidate());
        modBus.addListener((ModConfigEvent.Reloading event) -> UpgradeTable.invalidate());

        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> UpgradeTable.invalidate());
        NeoForge.EVENT_BUS.addListener(AnvilUpgrades::onAnvilUpdate);
        // Loads/regenerates metalmorph-tiers.toml at startup (which also logs the active tiers) and syncs it.
        TierConfigSync.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, MetalmorphConfig.SPEC);
    }
}
