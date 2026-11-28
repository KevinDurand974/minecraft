package dev.forgingtier.content;

import dev.forgingtier.ForgingTier;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The stone-tier upgrade material: nine cobblestone packed into one block.
 *
 * <p>Only registered when no other mod already provides a block named exactly {@code compressed_cobblestone}
 * (any namespace). NeoForge dispatches {@link RegisterEvent} phase by phase across <em>all</em> mods, so a
 * {@link EventPriority#LOWEST} listener runs after every other mod's normal registrations. When skipped, our
 * recipes/loot table are disabled by {@code neoforge:registered} conditions, tag entries are optional, and the
 * stone tier accepts the other mod's block through its {@code *:compressed_cobblestone} material entry.
 */
public final class ModContent {
    private static final Logger LOG = LoggerFactory.getLogger(ModContent.class);
    public static final String COMPRESSED_COBBLESTONE_PATH = "compressed_cobblestone";
    private static final Identifier COMPRESSED_COBBLESTONE_ID = Identifier.fromNamespaceAndPath(ForgingTier.ID, COMPRESSED_COBBLESTONE_PATH);

    private static Block ownBlock;
    private static Item ownItem;
    private static Identifier externalBlock;

    private ModContent() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, ModContent::onRegister);
        modBus.addListener(ModContent::creativeTabs);
    }

    /** True when this mod registered its own block (no other mod provides one). */
    public static boolean ownsCompressedCobblestone() {
        return ownBlock != null;
    }

    /** The compressed cobblestone item in use: ours, or the other mod's. */
    public static Optional<Item> compressedCobblestone() {
        if (ownItem != null) return Optional.of(ownItem);
        return externalBlock == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(externalBlock);
    }

    private static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.BLOCK) {
            Registry<Block> blocks = event.getRegistry(Registries.BLOCK);
            Optional<Identifier> other = blocks.keySet().stream()
                    .filter(id -> id.getPath().equals(COMPRESSED_COBBLESTONE_PATH) && !id.getNamespace().equals(ForgingTier.ID))
                    .min(Comparator.comparing(Identifier::toString));
            if (other.isPresent()) {
                externalBlock = other.get();
                LOG.info("Forging Tier: using {} provided by another mod; not registering {}", externalBlock, COMPRESSED_COBBLESTONE_ID);
                return;
            }
            event.register(Registries.BLOCK, COMPRESSED_COBBLESTONE_ID, () -> ownBlock = new Block(BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, COMPRESSED_COBBLESTONE_ID))
                    .mapColor(MapColor.STONE).strength(3.0F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
        } else if (event.getRegistryKey() == Registries.ITEM && ownBlock != null) {
            event.register(Registries.ITEM, COMPRESSED_COBBLESTONE_ID, () -> ownItem = new BlockItem(ownBlock, new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, COMPRESSED_COBBLESTONE_ID)).useBlockDescriptionPrefix()));
        }
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS && ownItem != null) event.accept(ownItem);
    }
}
