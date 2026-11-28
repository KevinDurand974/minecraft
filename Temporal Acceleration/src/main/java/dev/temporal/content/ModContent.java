package dev.temporal.content;

import dev.temporal.TemporalMod;
import dev.temporal.rules.TimeAccount;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Five numbered modules and two recipe-free creative variants, wrench and Clock Ticker. */
public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TemporalMod.ID);
    private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, TemporalMod.ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<ProtectorBlock> PROTECTOR_BLOCK =
            BLOCKS.registerBlock("temporal_protector", ProtectorBlock::new,
                    properties -> properties.noOcclusion().strength(3.5F, 6F)
                            .requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<ProtectorBlockEntity>> PROTECTOR_ENTITY =
            ENTITIES.register("temporal_protector", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    ProtectorBlockEntity::new, PROTECTOR_BLOCK.get()));
    public static final net.neoforged.neoforge.registries.DeferredBlock<ControllerBlock> CONTROLLER_BLOCK =
            BLOCKS.registerBlock("temporal_controller", ControllerBlock::new,
                    p -> p.noOcclusion().strength(3.5F, 6F).requiresCorrectToolForDrops()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<ControllerBlockEntity>> CONTROLLER_ENTITY =
            ENTITIES.register("temporal_controller", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    ControllerBlockEntity::new, CONTROLLER_BLOCK.get()));
    public static final net.neoforged.neoforge.registries.DeferredBlock<FuelGeneratorBlock> GENERATOR_BLOCK =
            BLOCKS.registerBlock("fuel_generator", FuelGeneratorBlock::new,
                    p -> p.strength(3.5F, 6F).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<FuelGeneratorBlockEntity>> GENERATOR_ENTITY =
            ENTITIES.register("fuel_generator", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    FuelGeneratorBlockEntity::new, GENERATOR_BLOCK.get()));
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, TemporalMod.ID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<ControllerMenu>> CONTROLLER_MENU =
            MENUS.register("temporal_controller", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new ControllerMenu(id, inventory, buffer.readBlockPos())));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<FuelGeneratorMenu>> GENERATOR_MENU =
            MENUS.register("fuel_generator", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new FuelGeneratorMenu(id, inventory, buffer.readBlockPos())));
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TemporalMod.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TemporalMod.ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.UUID>> LINK_IDENTITY =
            ATTACHMENTS.register("link_identity", () -> AttachmentType.builder(java.util.UUID::randomUUID)
                    .serialize(net.minecraft.core.UUIDUtil.CODEC.fieldOf("id")).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<TimeAccount>> TIME_ACCOUNT =
            ATTACHMENTS.register("time_account", () -> AttachmentType.builder(() -> new TimeAccount(0))
                    .serialize(TimeAccountCodec.CODEC)
                    .copyOnDeath()
                    .sync((holder, recipient) -> holder == recipient,
                            ByteBufCodecs.VAR_INT.map(TimeAccount::new, TimeAccount::stored))
                    .build());

    public static final DeferredItem<TimeReservoirItem> CLOCK_TICKER = ITEMS.registerItem("clock_ticker", TimeReservoirItem::new);
    public static final List<DeferredItem<AcceleratorModuleItem>> MODULE_ITEMS = List.of(
            module("tier_1_accelerator", 0), module("tier_2_accelerator", 1), module("tier_3_accelerator", 2),
            module("tier_4_accelerator", 3), module("tier_5_accelerator", 4));
    public static final DeferredItem<TimeReservoirItem> CREATIVE_CLOCK_TICKER = ITEMS.registerItem(
            "creative_clock_ticker", p -> new TimeReservoirItem(p, true));
    public static final DeferredItem<AcceleratorModuleItem> CREATIVE_MODULE = module("creative_accelerator", 5);
    public static final DeferredItem<ProtectionModuleItem> PROTECTION_MODULE =
            ITEMS.registerItem("protection_module", ProtectionModuleItem::new);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> PROTECTOR_ITEM =
            ITEMS.registerSimpleBlockItem(PROTECTOR_BLOCK);
    public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new);
    public static final DeferredItem<TargetLinkItem> TARGET_LINK = ITEMS.registerItem("target_link", TargetLinkItem::new);
    public static final DeferredItem<AdvancedTargetLinkItem> ADVANCED_TARGET_LINK = ITEMS.registerItem("advanced_target_link", AdvancedTargetLinkItem::new);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(CONTROLLER_BLOCK);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(GENERATOR_BLOCK);
    public static final DeferredItem<Item> EXPANSION_MATRIX = ITEMS.registerSimpleItem("expansion_matrix", p -> p.stacksTo(2));
    public static final DeferredItem<Item> RANGE_EXTENDER = ITEMS.registerSimpleItem("range_extender", p -> p.stacksTo(4));
    public static final DeferredItem<Item> SPEED_BOOSTER = ITEMS.registerSimpleItem("speed_booster", p -> p.stacksTo(4));
    public static final DeferredItem<Item> EFFICIENCY_UPGRADE = ITEMS.registerSimpleItem("efficiency_upgrade", p -> p.stacksTo(5));
    public static final DeferredItem<Item> CREATIVE_SPEED_BOOSTER = ITEMS.registerSimpleItem("creative_speed_booster", p -> p.stacksTo(1));

    private ModContent() {}

    private static DeferredItem<AcceleratorModuleItem> module(String id, int tier) {
        return ITEMS.registerItem(id, p -> new AcceleratorModuleItem(tier, p));
    }

    public static Item moduleItem(int tier) {
        if (tier == dev.temporal.rules.ModuleSettings.PROTECTION_TIER) return PROTECTION_MODULE.get();
        if (tier == dev.temporal.rules.ModuleSettings.PROTECTOR_TIER) return PROTECTOR_ITEM.get();
        if (tier == 5) return CREATIVE_MODULE.get();
        if (tier < 0 || tier >= MODULE_ITEMS.size()) throw new IllegalArgumentException("Invalid module tier");
        return MODULE_ITEMS.get(tier).get();
    }

    public static void register(IEventBus bus) {
        ITEMS.addAlias(Identifier.fromNamespaceAndPath(TemporalMod.ID, "time_reservoir"),
                Identifier.fromNamespaceAndPath(TemporalMod.ID, "clock_ticker"));
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        ITEMS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener(ModContent::addCreativeContents);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Energy.BLOCK,
                    CONTROLLER_ENTITY.get(), (entity, side) -> entity.energy);
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Energy.BLOCK,
                    GENERATOR_ENTITY.get(), (entity, side) -> entity.energy);
        });
    }

    private static void addCreativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            MODULE_ITEMS.forEach(event::accept);
            event.accept(CLOCK_TICKER);
            event.accept(WRENCH);
            event.accept(CREATIVE_CLOCK_TICKER);
            event.accept(CREATIVE_MODULE);
            event.accept(PROTECTION_MODULE);
            event.accept(PROTECTOR_ITEM);
            event.accept(TARGET_LINK);
            event.accept(ADVANCED_TARGET_LINK);
            event.accept(CONTROLLER_ITEM);
            event.accept(GENERATOR_ITEM);
            event.accept(EXPANSION_MATRIX);
            event.accept(RANGE_EXTENDER);
            event.accept(SPEED_BOOSTER);
            event.accept(EFFICIENCY_UPGRADE);
            event.accept(CREATIVE_SPEED_BOOSTER);
        }
    }
}
