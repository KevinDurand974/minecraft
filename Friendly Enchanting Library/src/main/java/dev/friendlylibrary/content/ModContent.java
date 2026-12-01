package dev.friendlylibrary.content;

import dev.friendlylibrary.FriendlyLibrary;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, FriendlyLibrary.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FriendlyLibrary.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FriendlyLibrary.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FriendlyLibrary.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, FriendlyLibrary.ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LibraryStock>> STOCK =
            COMPONENTS.register("stock", () -> DataComponentType.<LibraryStock>builder()
                    .persistent(LibraryStock.CODEC)
                    .networkSynchronized(LibraryStock.STREAM_CODEC)
                    .build());

    public static final DeferredBlock<LibraryBlock> LIBRARY_BLOCK =
            BLOCKS.registerBlock("friendly_enchanting_library", LibraryBlock::new,
                    p -> p.strength(5F, 1200F).sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK).noOcclusion());
    public static final DeferredItem<LibraryItem> LIBRARY_ITEM =
            ITEMS.registerItem("friendly_enchanting_library",
                    p -> new LibraryItem(LIBRARY_BLOCK.get(), p.useBlockDescriptionPrefix().fireResistant()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LibraryBlockEntity>> LIBRARY_ENTITY =
            ENTITIES.register("friendly_enchanting_library",
                    () -> new BlockEntityType<>(LibraryBlockEntity::new, LIBRARY_BLOCK.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<LibraryMenu>> LIBRARY_MENU =
            MENUS.register("friendly_enchanting_library", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new LibraryMenu(id, inventory, buffer.readBlockPos())));

    private ModContent() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(ModContent::addCreativeContents);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.Item.BLOCK, LIBRARY_ENTITY.get(),
                        (entity, side) -> entity.depositHandler()));
    }

    private static void addCreativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(LIBRARY_ITEM);
    }
}
