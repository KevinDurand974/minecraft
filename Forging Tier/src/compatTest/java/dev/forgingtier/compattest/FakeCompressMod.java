package dev.forgingtier.compattest;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/**
 * Dev-only stand-in for third-party mods, loaded only by the compatServer run; never packaged:
 * <ul>
 *   <li>ships "compressed_cobblestone" (Forging Tier must use it instead of its own);</li>
 *   <li>"testium" tools with no tier file, a bit stronger than iron (auto-discovery must rank them just above iron);</li>
 *   <li>a weak "voltium" pickaxe running on energy (must rank above every durability tool).</li>
 * </ul>
 */
@Mod(FakeCompressMod.ID)
public final class FakeCompressMod {
    public static final String ID = "fakecompress";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);

    private static final Supplier<DataComponentType<Integer>> ENERGY = COMPONENTS.registerComponentType("energy",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private static final ToolMaterial TESTIUM = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 300, 6.5F, 2.5F, 14,
            ItemTags.IRON_TOOL_MATERIALS);
    private static final ToolMaterial VOLTIUM = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 100, 4.0F, 1.0F, 5,
            ItemTags.STONE_TOOL_MATERIALS);

    private static final DeferredItem<?> VOLTIUM_PICKAXE;

    static {
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("compressed_cobblestone", p -> p.strength(3.0F)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("testium_block", p -> p.strength(3.0F)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("voltium_block", p -> p.strength(3.0F)));
        ITEMS.registerSimpleItem("testium_pickaxe", p -> p.pickaxe(TESTIUM, 1.0F, -2.8F));
        ITEMS.registerSimpleItem("testium_sword", p -> p.sword(TESTIUM, 3.0F, -2.4F));
        VOLTIUM_PICKAXE = ITEMS.registerSimpleItem("voltium_pickaxe",
                p -> p.pickaxe(VOLTIUM, 1.0F, -2.8F).component(DataComponents.UNBREAKABLE, Unit.INSTANCE));
    }

    public FakeCompressMod(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new ItemAccessEnergyHandler(access, ENERGY.get(), 100_000), VOLTIUM_PICKAXE.get()));
    }
}
