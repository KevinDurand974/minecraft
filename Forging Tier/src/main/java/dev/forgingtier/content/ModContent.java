package dev.forgingtier.content;

import dev.forgingtier.ForgingTier;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Upgrade-material blocks, each provided only when needed (see {@link CompatBlock}). NeoForge dispatches
 * {@link RegisterEvent} phase by phase across <em>all</em> mods, so the {@link EventPriority#LOWEST} listener runs
 * after every other mod's normal registrations and can see whether one already ships the same block.
 */
public final class ModContent {
    /** Stone tier: 9 cobblestone. Always useful. */
    public static final CompatBlock COMPRESSED_COBBLESTONE = new CompatBlock("compressed_cobblestone",
            p -> p.mapColor(MapColor.STONE).strength(3.0F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.STONE),
            () -> true, () -> true);

    /** Sandstone tier (Cyclic...): 9 sandstone. Only useful when some mod has sandstone tools. */
    public static final CompatBlock COMPRESSED_SANDSTONE = new CompatBlock("compressed_sandstone",
            p -> p.mapColor(MapColor.SAND).strength(2.4F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.STONE),
            () -> true, () -> CompatBlock.toolsExist("sandstone"));

    /** Cyclic's crystallized obsidian tier: 8 crystallized obsidian around a diamond block. Only with Cyclic. */
    public static final CompatBlock GEM_OBSIDIAN_BLOCK = new CompatBlock("gem_obsidian_block",
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(50.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST),
            () -> ModList.get().isLoaded("cyclic"), () -> true);

    public static final List<CompatBlock> ALL = List.of(COMPRESSED_COBBLESTONE, COMPRESSED_SANDSTONE, GEM_OBSIDIAN_BLOCK);

    private ModContent() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, (RegisterEvent event) -> ALL.forEach(block -> block.onRegister(event)));
        modBus.addListener(ModContent::creativeTabs);
    }

    public static Optional<CompatBlock> byPath(String path) {
        return ALL.stream().filter(block -> block.path().equals(path)).findFirst();
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (CompatBlock block : ALL)
            if (block.active()) block.ownItem().ifPresent(event::accept);
    }
}
