package dev.temporal.tests;

import dev.temporal.TemporalMod;
import dev.temporal.content.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@Mod(TemporalMod.ID)
public final class EnergyGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, TemporalMod.ID);
    public EnergyGameTests(IEventBus bus) {
        if (!Boolean.getBoolean("temporal.controllerGameTests")) return;
        FUNCTIONS.register("energy_accounting", () -> EnergyGameTests::accounting);
        FUNCTIONS.register("energy_transactions", () -> EnergyGameTests::transactions);
        FUNCTIONS.register("energy_efficiency", () -> EnergyGameTests::efficiency);
        FUNCTIONS.register("energy_starvation", () -> EnergyGameTests::starvation);
        FUNCTIONS.register("generator_fuel", () -> EnergyGameTests::fuel);
        FUNCTIONS.register("generator_transfer", () -> EnergyGameTests::transfer);
        FUNCTIONS.register("generator_menu", () -> EnergyGameTests::generatorMenu);
        FUNCTIONS.register(bus); bus.addListener(EnergyGameTests::register);
    }
    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath(TemporalMod.ID, name); }
    private static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(id("energy_tests"));
        for (String name : new String[]{"energy_accounting", "energy_transactions", "energy_efficiency", "energy_starvation", "generator_fuel", "generator_transfer", "generator_menu"}) {
            var data = new TestData<>(environment, id("wrench_fixture"), 100, 1, true, Rotation.NONE, false, 1, 1, true, 0);
            event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)), data));
        }
    }
    private static ControllerBlockEntity controller(GameTestHelper h, int x) {
        h.setBlock(new BlockPos(x, 1, 1), ModContent.CONTROLLER_BLOCK.get());
        return h.getBlockEntity(new BlockPos(x, 1, 1), ControllerBlockEntity.class);
    }
    private static FuelGeneratorBlockEntity generator(GameTestHelper h, int x) {
        h.setBlock(new BlockPos(x, 1, 1), ModContent.GENERATOR_BLOCK.get());
        return h.getBlockEntity(new BlockPos(x, 1, 1), FuelGeneratorBlockEntity.class);
    }
    private static void generatorMenu(GameTestHelper h) {
        var g = generator(h, 2);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "generator-ui-test"));
        var menu = new FuelGeneratorMenu(12, player.getInventory(), g);
        h.assertTrue(menu.slots.size() == 37, "Fuel plus all 36 player slots remain native");
        h.assertTrue(menu.getSlot(0).x == 40 && menu.getSlot(0).y == 58, "Fuel centered in approved socket");
        for (int row=0; row<3; row++) for (int col=0; col<9; col++) {
            var slot = menu.getSlot(1+row*9+col);
            h.assertTrue(slot.x == 44+col*18 && slot.y == 132+row*18, "Main inventory matches painted grid");
        }
        h.assertTrue(menu.getSlot(28).x == 44 && menu.getSlot(28).y == 191, "Hotbar gap matches approved preview");
        player.getInventory().setItem(0, new ItemStack(Items.COAL, 5));
        menu.quickMoveStack(player, 28);
        h.assertTrue(g.getItem(0).getCount() == 5 && player.getInventory().getItem(0).isEmpty(), "Shift-click still inserts fuel without duplication");
        menu.quickMoveStack(player, 0);
        h.assertTrue(g.getItem(0).isEmpty() && player.getInventory().getItem(8).getCount() == 5, "Shift-click returns fuel to player");
        g.energy.load(90_000);
        h.assertTrue(menu.energy() == 90_000, "RF remains synchronized across 16-bit data words");
        menu.removed(player); h.succeed();
    }
    private static void transactions(GameTestHelper h) {
        long[] clock = {5}; int[] dirty = {0};
        var buffer = new MachineEnergy(1000, () -> 100, () -> 80, () -> clock[0], () -> dirty[0]++);
        try (var probe = Transaction.openRoot()) { h.assertTrue(buffer.insert(1000, probe) == 100, "Simulated input obeys the cap"); }
        h.assertTrue(buffer.stored() == 0 && dirty[0] == 0, "Aborted transfer neither stores nor marks dirty");
        try (var transfer = Transaction.openRoot()) { h.assertTrue(buffer.insert(1000, transfer) == 100, "Abort restored input allowance"); transfer.commit(); }
        try (var otherFace = Transaction.openRoot()) { h.assertTrue(buffer.insert(1, otherFace) == 0, "Input cap is shared between faces"); }
        try (var probe = Transaction.openRoot()) { h.assertTrue(buffer.extract(1000, probe) == 80, "Output obeys cap"); }
        h.assertTrue(buffer.stored() == 100, "Output simulation rolled back");
        try (var transfer = Transaction.openRoot()) { h.assertTrue(buffer.extract(1000, transfer) == 80, "Output quota restored after simulation"); transfer.commit(); }
        try (var otherFace = Transaction.openRoot()) { h.assertTrue(buffer.extract(1, otherFace) == 0, "Output cap is shared between faces"); }
        clock[0]++;
        try (var transfer = Transaction.openRoot()) { h.assertTrue(buffer.insert(1000, transfer) == 100, "Quota renews next world tick"); transfer.commit(); }
        h.assertTrue(buffer.stored() == 120 && !buffer.spend(121) && buffer.stored() == 120, "Spending is all-or-nothing");
        h.assertTrue(buffer.spend(120) && buffer.stored() == 0 && buffer.generate(80) && !buffer.generate(1000), "Production respects capacity");
        buffer.load(Integer.MAX_VALUE); h.assertTrue(buffer.stored() == 1000, "Loaded energy is capped");
        buffer.load(-1); h.assertTrue(buffer.stored() == 0, "Negative loaded energy is rejected");
        var g = generator(h, 1); var c = controller(h, 2);
        g.energy.load(80); c.energy.load(9_999_983);
        FuelGeneratorBlockEntity.tick(h.getLevel(), g.getBlockPos(), g.getBlockState(), g);
        h.assertTrue(c.energy.stored() == 10_000_000 && g.energy.stored() == 63, "Partial recipient accepts exactly 17 RF without loss or duplication");
        h.succeed();
    }
    private static void efficiency(GameTestHelper h) {
        var c = controller(h, 3); var item = ModContent.EFFICIENCY_UPGRADE.get();
        c.setItem(27, new ItemStack(item, 3)); c.setItem(28, new ItemStack(item, 2));
        h.assertTrue(c.upgrades(item) == 5 && c.powerCost() == 7500, "Five items give additive 25% reduction across slots");
        h.assertTrue(!c.canPlaceItem(29, new ItemStack(item)), "Global limit is five, not five per slot");
        c.setItem(29, new ItemStack(item)); h.assertTrue(c.getItem(29).isEmpty(), "Server rejects a sixth item");
        c.removeItem(28, 2); c.setItem(27, new ItemStack(item, 5));
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var menu = new ControllerMenu(10, player.getInventory(), c);
        h.assertTrue(menu.getSlot(27).getMaxStackSize() == 5 && menu.getSlot(27).getMaxStackSize(new ItemStack(item)) == 5,
                "Native menu permits a full stack of five");
        c.energy.load(10_000);
        h.assertTrue(c.preparePower(true) && c.energy.stored() == 2500, "Real payment uses the discounted price");
        c.removeItem(27, 2);
        h.assertTrue(c.powerCost() == 8500 && c.preparePower(true) && c.energy.stored() == 1500,
                "Removing efficiency updates cost and cannot grant free power in the same tick");
        var restored = (ControllerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(c.getBlockPos(), c.getBlockState(),
                c.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(restored != null && restored.upgrades(item) == 3 && restored.powerCost() == 8500, "Efficiency survives save/reload");
        c.getItem(27).setCount(9);
        var normalized = (ControllerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(c.getBlockPos(), c.getBlockState(),
                c.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(normalized != null && normalized.upgrades(item) == 5, "Malformed saved stacks are capped at five");
        c.setItem(27, new ItemStack(item, 5));
        c.setItem(28, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(29, new ItemStack(ModContent.RANGE_EXTENDER.get(), 4));
        c.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        h.assertTrue(c.powerCost() == 252_000 && menu.powerCost() == 252_000, "Normal penalties are discounted in server and UI");
        c.setItem(30, new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get()));
        h.assertTrue(c.powerCost() == 504_000, "Creative penalties receive the same reduction");
        menu.removed(player); h.succeed();
    }
    private static void accounting(GameTestHelper h) {
        var c = controller(h, 3);
        h.assertTrue(c.powerCost() == 10_000, "Base draw must be 10,000 RF/t");
        c.energy.load(1_000_000);
        h.assertTrue(!c.preparePower(false) && c.energy.stored() == 1_000_000, "Idle draws nothing");
        h.assertTrue(c.preparePower(true) && c.energy.stored() == 990_000, "Active tick is prepaid once");
        h.assertTrue(c.preparePower(true) && c.energy.stored() == 990_000, "Repeated engine calls cannot charge twice");
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(28, new ItemStack(ModContent.RANGE_EXTENDER.get(), 4));
        c.setItem(29, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        h.assertTrue(c.powerCost() == 336_000, "Full normal price includes every upgrade penalty");
        c.setItem(30, new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get()));
        h.assertTrue(c.powerCost() == 672_000, "Creative is expensive, not free energy");
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var menu = new ControllerMenu(8, player.getInventory(), c);
        h.assertTrue(menu.energy() == 990_000 && menu.powerCost() == 672_000, "UI sync must preserve high 16 bits");
        var restored = (ControllerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(c.getBlockPos(), c.getBlockState(),
                c.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(restored != null && restored.energy.stored() == 990_000, "Stored controller RF survives reload");
        menu.removed(player);
        h.succeed();
    }
    private static void starvation(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), Blocks.FURNACE);
        var furnace = h.getBlockEntity(new BlockPos(1, 1, 1), net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
        var c = controller(h, 3);
        c.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        var seal = new ItemStack(ModContent.TARGET_LINK.get());
        BlockPos target = h.absolutePos(new BlockPos(1, 1, 1));
        var anchor = LinkAnchors.get(h.getLevel()).bind(h.getLevel(), target);
        h.assertTrue(anchor != null, "Furnace link must be bound");
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, seal, tag -> {
            tag.putString("temporal_dimension", h.getLevel().dimension().identifier().toString());
            tag.putLong("temporal_position", target.asLong()); tag.putString("temporal_incarnation", anchor.id().toString());
        });
        c.setItem(0, seal); c.configure(0, 32000);
        furnace.setItem(0, new ItemStack(Items.IRON_ORE)); furnace.setItem(1, new ItemStack(Items.COAL));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().shouldTickBlocksAt(target)
                && h.getLevel().shouldTickBlocksAt(c.getBlockPos()), "Wait until both chunks are simulated"))
                .thenIdle(5).thenExecute(() -> {
            h.assertTrue(furnace.getItem(2).isEmpty() && c.energy.stored() == 0 && c.powerStatus() == 2, "No extra furnace ticks without RF");
            h.assertTrue(c.speed(0) == 32000 && c.getItem(0).is(ModContent.TARGET_LINK.get()), "Starvation must preserve links and settings");
        }).thenSucceed();
    }
    private static void fuel(GameTestHelper h) {
        var g = generator(h, 1);
        g.setItem(0, new ItemStack(Items.COAL));
        FuelGeneratorBlockEntity.tick(h.getLevel(), g.getBlockPos(), g.getBlockState(), g);
        h.assertTrue(g.energy.stored() == 80 && g.duration() == 1600 && g.remaining() == 1599, "Coal burns for vanilla 1600 ticks at 80 RF/t");
        FuelGeneratorBlockEntity.tick(h.getLevel(), g.getBlockPos(), g.getBlockState(), g);
        h.assertTrue(g.energy.stored() == 80 && g.remaining() == 1599, "Temporal ticker calls cannot duplicate generation or burn fuel twice");
        var lava = generator(h, 5); lava.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        FuelGeneratorBlockEntity.tick(h.getLevel(), lava.getBlockPos(), lava.getBlockState(), lava);
        h.assertTrue(lava.getItem(0).is(Items.BUCKET) && lava.duration() == 20000, "Lava keeps its vanilla duration and empty bucket");
        g.energy.load(100_000);
        h.runAfterDelay(2, () -> {
            h.assertTrue(g.remaining() == 1599 && g.energy.stored() == 100_000, "Full buffer pauses without wasting already burning fuel");
            var restored = (FuelGeneratorBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(g.getBlockPos(), g.getBlockState(),
                    g.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(restored != null && restored.energy.stored() == 100_000 && restored.remaining() == 1599, "Generator energy and burn progress survive reload");
            h.succeed();
        });
    }
    private static void transfer(GameTestHelper h) {
        var g = generator(h, 1); var c = controller(h, 2);
        var capability = h.getLevel().getCapability(Capabilities.Energy.BLOCK, c.getBlockPos(), net.minecraft.core.Direction.WEST);
        h.assertTrue(capability != null, "Controller must expose the modern NeoForge Energy capability");
        try (var probe = Transaction.openRoot()) { h.assertTrue(capability.insert(2_000_000, probe) == 1_000_000, "Input is capped at 1M per tick"); }
        h.assertTrue(c.energy.stored() == 0, "A simulated insertion must not grant RF");
        g.setItem(0, new ItemStack(Items.COAL));
        h.runAfterDelay(3, () -> {
            h.assertTrue(c.energy.stored() > 0 && c.energy.stored() <= 240, "Generator must automatically supply its adjacent controller at at most 80 RF/t");
            h.succeed();
        });
    }
}
