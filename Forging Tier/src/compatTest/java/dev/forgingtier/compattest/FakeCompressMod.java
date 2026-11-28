package dev.forgingtier.compattest;

import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Dev-only stand-in for a third-party mod that already ships "compressed_cobblestone".
 * Loaded only by the compatServer run; never packaged.
 */
@Mod(FakeCompressMod.ID)
public final class FakeCompressMod {
    public static final String ID = "fakecompress";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);

    static {
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("compressed_cobblestone", p -> p.strength(3.0F)));
    }

    public FakeCompressMod(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
