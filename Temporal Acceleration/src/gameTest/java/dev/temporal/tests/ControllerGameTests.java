package dev.temporal.tests;

import dev.temporal.TemporalMod;
import dev.temporal.content.ControllerBlockEntity;
import dev.temporal.content.LinkAnchors;
import dev.temporal.content.ModContent;
import dev.temporal.content.TargetLinkItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Live server regressions, only present in development runs, enabled by runGameTestServer. */
@Mod(TemporalMod.ID)
public final class ControllerGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, TemporalMod.ID);
    public ControllerGameTests(IEventBus bus) {
        if (!Boolean.getBoolean("temporal.controllerGameTests")) return;
        FUNCTIONS.register("link_machine", () -> ControllerGameTests::machineIdentity);
        FUNCTIONS.register("link_crop", () -> ControllerGameTests::cropIdentity);
        FUNCTIONS.register("controller_slots", () -> ControllerGameTests::controllerSlots);
        FUNCTIONS.register("controller_acceleration", () -> ControllerGameTests::controllerAcceleration);
        FUNCTIONS.register("link_item_click", () -> ControllerGameTests::linkItemClick);
        FUNCTIONS.register("link_item_frozen", () -> ControllerGameTests::linkItemFrozen);
        FUNCTIONS.register("controller_controls", () -> ControllerGameTests::controllerControls);
        FUNCTIONS.register("module_speed_migration", () -> ControllerGameTests::moduleSpeedMigration);
        FUNCTIONS.register("advanced_selection", () -> ControllerGameTests::advancedSelection);
        FUNCTIONS.register("advanced_acceleration", () -> ControllerGameTests::advancedAcceleration);
        FUNCTIONS.register("advanced_protection", () -> ControllerGameTests::advancedProtection);
        FUNCTIONS.register("controller_speed_upgrades", () -> ControllerGameTests::controllerSpeedUpgrades);
        FUNCTIONS.register("controller_speed_persistence", () -> ControllerGameTests::controllerSpeedPersistence);
        FUNCTIONS.register("controller_upgrades", () -> ControllerGameTests::controllerUpgrades);
        FUNCTIONS.register("controller_upgrade_persistence", () -> ControllerGameTests::controllerUpgradePersistence);
        FUNCTIONS.register("controller_upgrade_range", () -> ControllerGameTests::controllerUpgradeRange);
        FUNCTIONS.register("controller_expanded_acceleration", () -> ControllerGameTests::controllerExpandedAcceleration);
        FUNCTIONS.register(bus);
        bus.addListener(ControllerGameTests::register);
    }
    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath(TemporalMod.ID, name); }
    private static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(id("controller_tests"));
        for (String name : new String[]{"link_machine", "link_crop", "controller_slots", "controller_acceleration", "link_item_click", "link_item_frozen", "controller_controls", "controller_speed_upgrades", "controller_speed_persistence", "module_speed_migration", "advanced_selection", "advanced_acceleration", "advanced_protection", "controller_upgrades", "controller_upgrade_persistence", "controller_upgrade_range", "controller_expanded_acceleration"}) {
            var info = new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 1, true,
                    Rotation.NONE, false, 1, 1, true, 0);
            event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)), info));
        }
    }
    private static BlockPos place(GameTestHelper h, int x, net.minecraft.world.level.block.Block block) {
        BlockPos relative = new BlockPos(x, 1, 1);
        h.setBlock(relative, block);
        return h.absolutePos(relative);
    }
    private static void machineIdentity(GameTestHelper h) {
        BlockPos pos = place(h, 1, Blocks.FURNACE);
        var ledger = LinkAnchors.get(h.getLevel());
        var original = ledger.bind(h.getLevel(), pos);
        h.assertTrue(original != null && ledger.valid(h.getLevel(), pos, original.id()), "New machine link must be valid");
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.LIT, true), 2);
        h.assertTrue(ledger.valid(h.getLevel(), pos, original.id()), "Lighting a furnace must preserve its identity");
        h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 2);
        h.assertTrue(!ledger.valid(h.getLevel(), pos, original.id()), "Same-type replacement without neighbor/loot events must invalidate");
        var next = ledger.bind(h.getLevel(), pos);
        h.assertTrue(next != null && !original.id().equals(next.id()), "Rebinding replacement needs new generation");
        h.succeed();
    }
    private static void cropIdentity(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 0, 1), Blocks.FARMLAND);
        BlockPos pos = place(h, 1, Blocks.WHEAT);
        var ledger = LinkAnchors.get(h.getLevel());
        var original = ledger.bind(h.getLevel(), pos);
        h.assertTrue(original != null, "Crop link expected");
        h.getLevel().setBlock(pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3), 2);
        h.assertTrue(ledger.valid(h.getLevel(), pos, original.id()), "Crop growth must preserve link");
        h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        h.getLevel().setBlock(pos, Blocks.WHEAT.defaultBlockState(), 2);
        h.assertTrue(!ledger.valid(h.getLevel(), pos, original.id()), "Harvest then replant must invalidate old link");
        h.succeed();
    }
    private static ItemStack link(GameTestHelper h, BlockPos target) {
        var anchor = LinkAnchors.get(h.getLevel()).bind(h.getLevel(), target);
        h.assertTrue(anchor != null, "Target anchor expected");
        ItemStack stack = new ItemStack(ModContent.TARGET_LINK.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString("temporal_dimension", h.getLevel().dimension().identifier().toString());
            tag.putLong("temporal_position", target.asLong());
            tag.putString("temporal_incarnation", anchor.id().toString());
        });
        return stack;
    }
    private static void linkItemFrozen(GameTestHelper h) {
        var manager = h.getLevel().tickRateManager();
        manager.setFrozen(true);
        manager.tick();
        try {
            h.assertTrue(!manager.runsNormally(), "Reproduction requires simulation to be frozen");
            bindThroughItemClick(h);
            // A ready, configured link must still never execute extra ticks under freeze.
            var furnace = h.getBlockEntity(new BlockPos(1, 1, 1), net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
            furnace.setItem(0, new ItemStack(Items.IRON_ORE));
            furnace.setItem(1, new ItemStack(Items.COAL));
            place(h, 3, ModContent.CONTROLLER_BLOCK.get());
            var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
            controller.setItem(0, link(h, h.absolutePos(new BlockPos(1, 1, 1))));
            controller.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
            controller.configure(0, 32000);
            h.assertTrue(controller.speed(0) >= 32000, "Configuring a linked target must also work during freeze");
            dev.temporal.engine.AccelerationEngine.beginLevelTick(
                    new net.neoforged.neoforge.event.tick.LevelTickEvent.Pre(() -> true, h.getLevel()));
            dev.temporal.engine.AccelerationEngine.endLevelTick(
                    new net.neoforged.neoforge.event.tick.LevelTickEvent.Post(() -> true, h.getLevel()));
            h.assertTrue(furnace.getItem(2).isEmpty(), "Frozen simulation must not smelt the linked furnace");
        } finally {
            manager.setFrozen(false);
            manager.tick();
        }
        h.succeed();
    }
    private static void linkItemClick(GameTestHelper h) {
        bindThroughItemClick(h);
        h.succeed();
    }
    private static void bindThroughItemClick(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var stack = new ItemStack(ModContent.TARGET_LINK.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(target),
                net.minecraft.core.Direction.NORTH, target, false);
        var context = new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        ModContent.TARGET_LINK.get().onItemUseFirst(stack, context);
        h.assertTrue(TargetLinkItem.link(stack) != null, "Right-clicking a vanilla furnace must bind the actual held seal");
    }
    private static void controllerAcceleration(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var furnace = h.getBlockEntity(new BlockPos(1, 1, 1), net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
        var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        controller.setItem(0, link(h, target));
        controller.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        controller.configure(0, 32000);
        controller.energy.load(10_000_000);
        h.assertTrue(controller.speed(0) >= 32000, "Acceleration regression requires default Tier 5 ceiling");
        h.startSequence().thenWaitUntil(() -> {
            assertSimulating(h, target);
            assertSimulating(h, controller.getBlockPos());
        }).thenExecute(() -> {
            furnace.setItem(0, new ItemStack(Items.IRON_ORE));
            furnace.setItem(1, new ItemStack(Items.COAL));
        }).thenIdle(5).thenExecute(() ->
                h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "Linked furnace must smelt within five simulated ticks, not vanilla 200 ticks")
        ).thenSucceed();
    }
    private static void assertSimulating(GameTestHelper h, BlockPos pos) {
        var level = h.getLevel();
        var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
        h.assertTrue(level.tickRateManager().runsNormally() && level.shouldTickBlocksAt(pos)
                && level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack(pos))
                && chunk instanceof net.minecraft.world.level.chunk.LevelChunk loaded
                && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING),
                "Wait for the real simulation gate at " + pos + " before starting the five-tick cooking assertion");
    }
    private static void controllerControls(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        controller.setItem(0, link(h, target));
        controller.configure(0, 0);
        h.assertTrue(controller.speed(0) == 100, "Legacy sub-baseline controller speeds become normal speed");
        controller.configure(0, 150);
        h.assertTrue(controller.speed(0) == 150, "Exact typed speeds must not snap to slider steps");
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var menu = new dev.temporal.content.ControllerMenu(1, player.getInventory(), controller);
        try {
            for (int i = 0; i < 9; i++) {
                var slot = menu.getSlot(i);
                h.assertTrue(slot.x == 70 + i * 18 && slot.y == 111, "Nine target slots must form a horizontal row");
                h.assertTrue(slot.getMaxStackSize() == 1, "Horizontal layout must still limit stacks to one");
            }
        } finally { menu.removed(player); }
        h.succeed();
    }
    private static void moduleSpeedMigration(GameTestHelper h) {
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var original = new dev.temporal.content.AcceleratorModules.Module(java.util.UUID.randomUUID(),
                h.absolutePos(new BlockPos(1, 1, 1)), net.minecraft.core.Direction.NORTH,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(Blocks.FURNACE), java.util.UUID.randomUUID(), 0, 0, 0, 100);
        for (int old : new int[] {0, 40, 99, 100, 150}) {
            var json = dev.temporal.content.AcceleratorModules.Module.CODEC.encodeStart(ops, original).getOrThrow().getAsJsonObject();
            json.addProperty("speed", old);
            var decoded = dev.temporal.content.AcceleratorModules.Module.CODEC.parse(ops, json).getOrThrow();
            h.assertTrue(decoded.speedPercent() == Math.max(100, old), "Saved module speeds below 100 must normalize without rejecting data");
        }
        for (int tier : new int[] {6, 7}) {
            var shield = new dev.temporal.content.AcceleratorModules.Module(original.id(), original.pos(), original.face(),
                    original.host(), original.owner(), tier, 1, 1, 0);
            var json = dev.temporal.content.AcceleratorModules.Module.CODEC.encodeStart(ops, shield).getOrThrow();
            var decoded = dev.temporal.content.AcceleratorModules.Module.CODEC.parse(ops, json).getOrThrow();
            h.assertTrue(decoded.speedPercent() == 0, "Protection zero sentinel must survive codec round-trip");
        }
        h.succeed();
    }
    private static void clickAdvanced(GameTestHelper h, ItemStack stack, BlockPos pos) {
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                net.minecraft.core.Direction.NORTH, pos, false);
        ModContent.ADVANCED_TARGET_LINK.get().onItemUseFirst(stack,
                new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
    }
    private static void advancedSelection(GameTestHelper h) {
        var stack = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        BlockPos a = place(h, 1, Blocks.STONE);
        clickAdvanced(h, stack, a);
        h.assertTrue(TargetLinkItem.link(stack) == null, "One corner alone must not be admitted into a controller");
        clickAdvanced(h, stack, a.offset(18, 0, 0));
        h.assertTrue(TargetLinkItem.link(stack) == null, "Nineteen inclusive cells must be refused");
        clickAdvanced(h, stack, a.offset(17, 0, 0));
        var link = TargetLinkItem.link(stack);
        h.assertTrue(link != null && link.end() != null && link.area().volume() == 18, "Correcting B must bind exactly eighteen cells");
        var reversed = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        clickAdvanced(h, reversed, a.offset(17, 0, 0)); clickAdvanced(h, reversed, a);
        h.assertTrue(link.sameTarget(TargetLinkItem.link(reversed)), "Reversed corners must identify the same target area");
        var malformed = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, malformed, tag -> tag.putLong("temporal_area_end", a.offset(1000, 0, 0).asLong()));
        h.assertTrue(TargetLinkItem.link(malformed) == null, "Oversized saved metadata must be rejected before enumeration");
        clickAdvanced(h, stack, a);
        h.assertTrue(TargetLinkItem.link(stack) == null, "Starting another selection clears the previous completed link");
        h.succeed();
    }
    private static void advancedAcceleration(GameTestHelper h) {
        BlockPos a = place(h, 1, Blocks.FURNACE);
        BlockPos b = place(h, 2, Blocks.FURNACE);
        h.setBlock(new BlockPos(1, 1, 2), Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        for (var p : new BlockPos[]{a, b, h.absolutePos(new BlockPos(1, 1, 2))}) {
            var f = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(p);
            f.setItem(0, new ItemStack(Items.IRON_ORE)); f.setItem(1, new ItemStack(Items.COAL));
        }
        var stack = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        clickAdvanced(h, stack, a); clickAdvanced(h, stack, b);
        var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        h.assertTrue(controller.canPlaceItem(0, stack), "Existing controller slots must accept advanced links");
        controller.setItem(0, stack);
        h.assertTrue(controller.status(0) == 1, "A loaded compatible area must become ready");
        controller.setItem(1, stack.copy());
        h.assertTrue(controller.status(1) == 5, "Duplicate area must not double its acceleration");
        controller.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        controller.configure(0, 32000);
        controller.energy.load(10_000_000);
        var guard = controller.activeGuard(0, TargetLinkItem.link(controller.getItem(0)));
        h.assertTrue(guard.getAsBoolean(), "Fresh frame admission must be active");
        CustomData.update(DataComponents.CUSTOM_DATA, controller.getItem(0), tag -> tag.putBoolean("test_metadata_changed", true));
        h.assertTrue(!guard.getAsBoolean(), "In-place metadata changes must invalidate a frame guard without reparsing every extra tick");
        controller.setChanged();
        h.runAfterDelay(5, () -> {
            for (var p : new BlockPos[]{a, b}) {
                var f = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(p);
                h.assertTrue(f.getItem(2).is(Items.IRON_INGOT), "Every furnace inside the selected rectangle must accelerate");
            }
            var outside = h.getBlockEntity(new BlockPos(1, 1, 2), net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
            h.assertTrue(outside.getItem(2).isEmpty(), "The adjacent furnace outside the rectangle must remain unaccelerated");
            h.succeed();
        });
    }
    private static void advancedProtection(GameTestHelper h) {
        BlockPos a = place(h, 1, Blocks.FURNACE), b = place(h, 2, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        for (var p : new BlockPos[]{a, b}) {
            var f = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(p);
            f.setItem(0, new ItemStack(Items.IRON_ORE)); f.setItem(1, new ItemStack(Items.COAL));
        }
        var stack = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        clickAdvanced(h, stack, a); clickAdvanced(h, stack, b);
        var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        var wrongDimension = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, wrongDimension, tag -> tag.putString("temporal_dimension", "minecraft:the_nether"));
        controller.setItem(0, wrongDimension);
        h.assertTrue(controller.status(0) == 2, "Advanced links must not cross dimensions");
        var far = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, far, tag -> {
            tag.putLong("temporal_position", controller.getBlockPos().offset(32, 0, 0).asLong());
            tag.putLong("temporal_area_end", controller.getBlockPos().offset(33, 0, 0).asLong());
        });
        controller.setItem(0, far);
        h.assertTrue(controller.status(0) == 2, "Both corners, not only A, must fit the reach cube");
        controller.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        controller.setItem(0, stack); controller.configure(0, 32000);
        controller.energy.load(10_000_000);
        var data = dev.temporal.content.AcceleratorModules.get(h.getLevel());
        var shield = new dev.temporal.content.AcceleratorModules.Module(java.util.UUID.randomUUID(), a,
                net.minecraft.core.Direction.NORTH, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(Blocks.FURNACE),
                java.util.UUID.randomUUID(), dev.temporal.rules.ModuleSettings.PROTECTION_TIER, 0, 0, 0);
        h.assertTrue(data.install(shield), "Install individual protection for the first cell");
        h.runAfterDelay(5, () -> {
            try {
                var protectedFurnace = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(a);
                var unprotectedFurnace = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(b);
                h.assertTrue(protectedFurnace.getItem(2).isEmpty(), "A protected cell must never receive extra ticks from its area link");
                h.assertTrue(unprotectedFurnace.getItem(2).is(Items.IRON_INGOT), "Protection of one cell must not stop another eligible cell");
                h.succeed();
            } finally { data.remove(a); }
        });
    }
    private static void controllerUpgrades(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        var seal = link(h, target);
        c.setItem(9, seal);
        h.assertTrue(c.getItem(9).isEmpty(), "Locked rows reject insertion");
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        h.assertTrue(c.targetSlots() == 27, "Two stacked matrices unlock all three rows");
        h.assertTrue(!c.canPlaceItem(28, new ItemStack(ModContent.EXPANSION_MATRIX.get())), "Matrix cap applies across the full grid");
        c.setItem(18, seal);
        h.assertTrue(c.removeItem(27, 2).isEmpty() && c.removeItemNoUpdate(27).isEmpty(), "Occupied last row prevents extraction through either container removal API");
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var inv = player.getInventory();
        var saved = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < inv.getContainerSize(); i++) saved.add(inv.getItem(i).copy());
        var menu = new dev.temporal.content.ControllerMenu(1, inv, c);
        try {
            menu.setUpgradePanelVisible(false);
            for (int i = 27; i < 31; i++) h.assertTrue(!menu.getSlot(i).isActive(), "Collapsed upgrade panel hides all four native slots");
            h.assertTrue(c.targetSlots() == 27 && !menu.getSlot(18).getItem().isEmpty(), "Collapsing the panel must not disable upgrades or target rows");
            menu.setUpgradePanelVisible(true);
            for (int i = 27; i < 31; i++) h.assertTrue(menu.getSlot(i).isActive(), "Expanding the panel restores the same native slots");
            inv.setItem(8, new ItemStack(Items.STONE));
            menu.clicked(27, 8, net.minecraft.world.inventory.ContainerInput.SWAP, player);
            h.assertTrue(c.getItem(27).getCount() == 2 && inv.getItem(8).is(Items.STONE), "Hotbar swapping cannot lock occupied rows");
            menu.setCarried(new ItemStack(ModContent.RANGE_EXTENDER.get()));
            menu.clicked(27, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
            h.assertTrue(c.getItem(27).getCount() == 2 && menu.getCarried().is(ModContent.RANGE_EXTENDER.get()), "Cursor replacement cannot duplicate or remove required upgrades");
            menu.setCarried(ItemStack.EMPTY);
            h.assertTrue(menu.quickMoveStack(player, 27).isEmpty(), "Shift-click respects required expansion");
            c.removeItem(18, 1); c.setItem(9, seal.copy());
            h.assertTrue(!menu.quickMoveStack(player, 27).isEmpty() && c.getItem(27).getCount() == 1 && c.targetSlots() == 18,
                    "Shift-click removes only the spare matrix from a stack");
            h.assertTrue(c.removeItem(27, 1).isEmpty(), "The last required matrix remains protected");
            menu.setCarried(new ItemStack(ModContent.EXPANSION_MATRIX.get()));
            menu.clicked(27, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
            h.assertTrue(c.getItem(27).getCount() == 2 && menu.getCarried().isEmpty(), "Normal mouse insertion can stack onto an upgrade required by an occupied row");
            menu.clicked(27, 1, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
            h.assertTrue(c.getItem(27).getCount() == 1 && menu.getCarried().getCount() == 1, "Right-click extraction takes only the spare matrix");
            menu.setCarried(ItemStack.EMPTY);
            h.assertTrue(!c.canTakeItem(new net.minecraft.world.SimpleContainer(5), 27, c.getItem(27)), "Hopper admission rejects the last required matrix");
            for (int i = 0; i < 27; i++) {
                var slot = menu.getSlot(i);
                h.assertTrue(slot.x == 70 + (i % 9) * 18 && slot.y == 111 + (i / 9) * 18, "Three horizontal rows keep stable slot indices");
            }
            h.assertTrue(!menu.getSlot(18).isActive(), "Removed row no longer accepts native inventory input");
        } finally {
            menu.setCarried(ItemStack.EMPTY); menu.removed(player);
            for (int i = 0; i < saved.size(); i++) inv.setItem(i, saved.get(i));
        }
        c.setItem(28, new ItemStack(ModContent.RANGE_EXTENDER.get(), 2));
        c.setItem(29, new ItemStack(ModContent.RANGE_EXTENDER.get(), 2));
        h.assertTrue(c.radius() == 48 && !c.canPlaceItem(30, new ItemStack(ModContent.RANGE_EXTENDER.get())), "Four extenders across two slots set the maximum radius");
        c.removeItem(28, 1);
        h.assertTrue(c.radius() == 40, "Removing a range upgrade updates radius immediately");
        h.succeed();
    }
    private static void controllerExpandedAcceleration(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var furnace = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getLevel().getBlockEntity(target);
        furnace.setItem(0, new ItemStack(Items.IRON_ORE)); furnace.setItem(1, new ItemStack(Items.COAL));
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(30, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        c.setItem(26, link(h, target)); c.configure(26, 32000);
        c.energy.load(10_000_000);
        h.runAfterDelay(5, () -> {
            h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "The final unlocked slot participates in real shared-engine acceleration");
            h.succeed();
        });
    }
    private static void controllerSpeedUpgrades(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        c.setItem(0, link(h, target));
        h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(0), "No upgrade means exactly Tier 1");
        for (int count = 1; count <= 4; count++) {
            c.setItem(27, new ItemStack(ModContent.SPEED_BOOSTER.get(), count));
            c.configure(0, Integer.MAX_VALUE);
            h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(count)
                    && c.speed(0) == c.ceiling(), "One Speed Booster adds exactly one module tier");
        }
        h.assertTrue(!c.canPlaceItem(28, new ItemStack(ModContent.SPEED_BOOSTER.get())), "Four boosters maximum across all slots");
        var guard = c.activeGuard(0, TargetLinkItem.link(c.getItem(0)));
        c.removeItem(27, 2);
        h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(2) && c.speed(0) <= c.ceiling()
                && !guard.getAsBoolean(), "Removal immediately lowers every speed and invalidates in-flight work");
        c.setItem(28, new ItemStack(ModContent.SPEED_BOOSTER.get(), 2));
        h.assertTrue(!c.canPlaceItem(29, new ItemStack(ModContent.SPEED_BOOSTER.get())), "Split booster stacks share the same four-item cap");
        c.setItem(29, new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get()));
        h.assertTrue(!c.canPlaceItem(30, new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get())), "Only one creative upgrade per controller");
        c.configure(0, Integer.MAX_VALUE);
        h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(5) && c.speed(0) == c.ceiling(), "Creative upgrade uses the creative module ceiling");
        boolean creative = dev.temporal.config.ServerConfig.CREATIVE_MODULE_ENABLED.getAsBoolean();
        try {
            dev.temporal.config.ServerConfig.CREATIVE_MODULE_ENABLED.set(false);
            h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(4) && c.speed(0) <= c.ceiling(), "Disabling creative modules also disables the creative speed bypass");
        } finally { dev.temporal.config.ServerConfig.CREATIVE_MODULE_ENABLED.set(creative); }
        c.removeItem(29, 1); c.removeItem(27, 4); c.removeItem(28, 4);
        h.assertTrue(c.ceiling() == dev.temporal.config.ServerConfig.moduleMaxSpeed(0) && c.speed(0) <= c.ceiling(), "Removing every speed upgrade restores Tier 1 without losing links");
        h.succeed();
    }
    private static void controllerSpeedPersistence(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(28, new ItemStack(ModContent.RANGE_EXTENDER.get(), 4));
        c.setItem(29, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        c.setItem(30, new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get()));
        c.setItem(26, link(h, target)); c.configure(26, Integer.MAX_VALUE);
        var restored = (ControllerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                c.getBlockPos(), c.getBlockState(), c.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(restored != null && restored.targetSlots() == 27 && restored.radius() == 48
                && restored.upgrades(ModContent.SPEED_BOOSTER.get()) == 4 && restored.upgrades(ModContent.CREATIVE_SPEED_BOOSTER.get()) == 1
                && restored.speed(26) == c.ceiling(), "All four upgrade types and creative speed survive save/reload");
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var client = new dev.temporal.content.ControllerMenu(20, player.getInventory(), c.getBlockPos());
        client.setData(27 * 3, c.ceiling() & 65535); client.setData(27 * 3 + 1, c.ceiling() >>> 16);
        h.assertTrue(client.ceiling() == c.ceiling(), "Creative ceiling synchronizes through both 16-bit menu fields");
        var menu = new dev.temporal.content.ControllerMenu(21, player.getInventory(), c);
        try {
            h.assertTrue(menu.getSlot(29).getMaxStackSize(new ItemStack(ModContent.SPEED_BOOSTER.get())) == 4
                    && menu.getSlot(30).getMaxStackSize(new ItemStack(ModContent.CREATIVE_SPEED_BOOSTER.get())) == 1,
                    "Native menu stack limits match both upgrade types");
        } finally { menu.removed(player); client.removed(player); }
        h.succeed();
    }
    private static void controllerUpgradePersistence(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(28, new ItemStack(ModContent.RANGE_EXTENDER.get(), 4));
        c.setItem(26, link(h, target)); c.configure(26, 150);
        var tag = c.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = (ControllerBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                c.getBlockPos(), c.getBlockState(), tag, h.getLevel().registryAccess());
        h.assertTrue(restored != null && restored.targetSlots() == 27 && restored.radius() == 48
                && !restored.getItem(26).isEmpty() && restored.speed(26) == 150, "Save/reload preserves all extra rows, speeds and stacked upgrades");
        h.assertTrue(c.getUpdateTag(h.getLevel().registryAccess()).getIntOr("view_radius", 0) == 48,
                "Private zone renderer receives actual upgraded radius without inventory metadata");
        h.succeed();
    }
    private static void controllerUpgradeRange(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var c = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        var area = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        clickAdvanced(h, area, target); clickAdvanced(h, area, target);
        CustomData.update(DataComponents.CUSTOM_DATA, area, tag -> {
            tag.putLong("temporal_position", c.getBlockPos().offset(17, 0, 0).asLong());
            tag.putLong("temporal_area_end", c.getBlockPos().offset(18, 0, 0).asLong());
        });
        c.setItem(0, area);
        h.assertTrue(c.status(0) == 2, "Both area endpoints must fit the base sixteen-block radius");
        c.setItem(27, new ItemStack(ModContent.RANGE_EXTENDER.get()));
        h.assertTrue(c.radius() == 24 && c.status(0) != 2, "Range upgrade admits both endpoints without force-loading them");
        c.removeItem(27, 1);
        h.assertTrue(c.status(0) == 2, "Removing range upgrade disables out-of-reach targets without deleting links");
        h.succeed();
    }
    private static void controllerSlots(GameTestHelper h) {
        BlockPos target = place(h, 1, Blocks.FURNACE);
        place(h, 3, ModContent.CONTROLLER_BLOCK.get());
        var controller = h.getBlockEntity(new BlockPos(3, 1, 1), ControllerBlockEntity.class);
        ItemStack bound = link(h, target);
        h.assertTrue(controller.getContainerSize() == 31 && controller.targetSlots() == 9 && controller.radius() == 16, "Nine base targets and four upgrade slots, base radius sixteen");
        h.assertTrue(!controller.canPlaceItem(0, new ItemStack(Items.STONE)), "Ordinary items rejected");
        h.assertTrue(!controller.canPlaceItem(0, new ItemStack(ModContent.TARGET_LINK.get())), "Unbound links rejected");
        controller.setItem(0, bound);
        h.assertTrue(controller.status(0) == 1 && controller.speed(0) == Math.min(100, controller.ceiling()), "Bound link must activate at base speed");
        controller.configure(0, Integer.MAX_VALUE);
        h.assertTrue(controller.speed(0) == controller.ceiling(), "Speed cannot exceed the current upgraded tier");
        controller.setItem(1, bound.copy());
        h.assertTrue(controller.status(1) == 5, "Duplicate target must not stack in same controller");
        controller.setItem(0, ItemStack.EMPTY);
        controller.setItem(0, bound.copy());
        h.assertTrue(controller.speed(0) == Math.min(100, controller.ceiling()), "New insertion resets speed");
        h.getLevel().setBlock(target, Blocks.AIR.defaultBlockState(), 2);
        h.getLevel().setBlock(target, Blocks.FURNACE.defaultBlockState(), 2);
        h.assertTrue(controller.status(0) == 3, "Earlier broken-machine link must remain stale");
        controller.setItem(1, link(h, target));
        h.assertTrue(controller.status(1) == 1, "Stale earlier links must not mark a valid replacement as duplicate");
        var area = new ItemStack(ModContent.ADVANCED_TARGET_LINK.get());
        clickAdvanced(h, area, target); clickAdvanced(h, area, target);
        controller.setItem(1, area);
        h.assertTrue(controller.status(1) == 1, "Stale normal links must not suppress a one-cell advanced area");
        h.succeed();
    }
}
