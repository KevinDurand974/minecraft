package dev.crackstick.content;

import dev.crackstick.CrackStick;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrackStick.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrackStick.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CrackStick.ID);

    public static final DeferredBlock<CrackStickBlock> CRACK_STICK_BLOCK =
            BLOCKS.registerBlock("crack_stick", CrackStickBlock::new, p -> p
                    .mapColor(MapColor.SNOW)
                    .noCollision()
                    .noOcclusion()
                    .instabreak()
                    .lightLevel(state -> CrackStick.LIGHT_LEVEL)
                    .sound(SoundType.WOOD)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<CrackStickItem> CRACK_STICK_ITEM =
            ITEMS.registerItem("crack_stick", p -> new CrackStickItem(CRACK_STICK_BLOCK.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownCrackStick>> THROWN_CRACK_STICK =
            ENTITIES.register("crack_stick", key -> EntityType.Builder.<ThrownCrackStick>of(ThrownCrackStick::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

    private ModContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(ModContent::addCreativeContents);
    }

    private static void addCreativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CRACK_STICK_ITEM);
    }
}
