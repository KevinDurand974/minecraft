package dev.temporal.tests;

import com.mojang.authlib.GameProfile;
import dev.temporal.TemporalMod;
import dev.temporal.content.*;
import dev.temporal.network.ModulePackets;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(TemporalMod.ID)
public final class WrenchGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, TemporalMod.ID);
    public WrenchGameTests(IEventBus bus) {
        if (!Boolean.getBoolean("temporal.controllerGameTests")) return;
        FUNCTIONS.register("wrench_rotation", () -> WrenchGameTests::rotation);
        FUNCTIONS.register("wrench_dismantling", () -> WrenchGameTests::dismantling);
        FUNCTIONS.register("wrench_break_protection", () -> WrenchGameTests::breakProtection);
        FUNCTIONS.register("wrench_module_priority", () -> WrenchGameTests::modulePriority);
        FUNCTIONS.register("wrench_permissions", () -> WrenchGameTests::permissions);
        FUNCTIONS.register("protector_mounting", () -> WrenchGameTests::protectorMounting);
        FUNCTIONS.register(bus); bus.addListener(WrenchGameTests::register);
    }
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(TemporalMod.ID, path); }
    private static void register(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(id("wrench_tests"));
        for (String name : new String[]{"wrench_rotation", "wrench_dismantling", "wrench_break_protection", "wrench_module_priority", "wrench_permissions", "protector_mounting"}) {
            var data = new TestData<>(env, id("wrench_fixture"), 100, 1, true, Rotation.NONE, false, 1, 1, true, 0);
            event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)), data));
        }
    }
    private static ServerPlayer player(GameTestHelper h, BlockPos pos) {
        h.assertTrue(h.getBounds().contains(Vec3.atCenterOf(pos)), "Test machine is inside its reserved, cleared structure");
        var p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "wrench-test"));
        p.setGameMode(GameType.SURVIVAL); p.setHealth(20);
        p.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.WRENCH.get()));
        return p;
    }
    private static void click(ServerPlayer p, BlockPos pos, boolean sneak, InteractionHand hand) {
        p.setShiftKeyDown(sneak);
        var context = new UseOnContext(p, hand, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        ModContent.WRENCH.get().onItemUseFirst(p.getItemInHand(hand), context);
    }
    private static int drops(GameTestHelper h, BlockPos pos, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }
    private static ItemStack link(GameTestHelper h, BlockPos pos) {
        var a = LinkAnchors.get(h.getLevel()).bind(h.getLevel(), pos);
        var stack = new ItemStack(ModContent.TARGET_LINK.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString("temporal_dimension", h.getLevel().dimension().identifier().toString());
            tag.putLong("temporal_position", pos.asLong()); tag.putString("temporal_incarnation", a.id().toString());
        });
        return stack;
    }
    private static AcceleratorModules.Module attach(GameTestHelper h, BlockPos pos, UUID owner, int tier) {
        var data = AcceleratorModules.get(h.getLevel());
        data.remove(pos);
        var m = new AcceleratorModules.Module(UUID.randomUUID(), pos, Direction.UP,
                BuiltInRegistries.BLOCK.getKey(h.getLevel().getBlockState(pos).getBlock()), owner, tier,
                tier == 7 ? 1 : 0, tier == 7 ? 1 : 0, tier >= 6 ? 0 : 100);
        h.assertTrue(data.install(m), "Attachment fixture installs"); return m;
    }
    private static void protectorMounting(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(3, 2, 3)); var p = player(h, pos);
        var block = ModContent.PROTECTOR_BLOCK.get();
        h.assertTrue(block.defaultBlockState().getValue(ProtectorBlock.FACING) == Direction.UP, "Old states default to floor placement");
        for (var face : Direction.values()) {
            var support = pos.relative(face.getOpposite()); h.getLevel().setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            var context = new net.minecraft.world.item.context.BlockPlaceContext(p, InteractionHand.MAIN_HAND,
                    new ItemStack(ModContent.PROTECTOR_ITEM.get()),
                    new BlockHitResult(Vec3.atCenterOf(support), face, support, false));
            AcceleratorModules.get(h.getLevel()).remove(pos);
            var state = block.getStateForPlacement(context);
            h.assertTrue(state != null && state.getValue(ProtectorBlock.FACING) == face, "Mount looks out from the clicked face: " + face);
            h.getLevel().setBlockAndUpdate(pos, state);
            block.setPlacedBy(h.getLevel(), pos, state, p, new ItemStack(ModContent.PROTECTOR_ITEM.get()));
            var module = AcceleratorModules.get(h.getLevel()).at(pos);
            h.assertTrue(module != null && module.face() == face && module.owner().equals(p.getUUID()), "Orientation preserves functional owned protection");
            var bounds = state.getShape(h.getLevel(), pos).bounds();
            double thickness = switch (face.getAxis()) { case X -> bounds.getXsize(); case Y -> bounds.getYsize(); case Z -> bounds.getZsize(); };
            h.assertTrue(Math.abs(thickness - 1.3/16) < 0.000001, "Selection/collision stays thin along the mounting normal");
        }
        h.succeed();
    }
    private static void rotation(GameTestHelper h) {
        var relative = new BlockPos(1, 1, 1); h.setBlock(relative, ModContent.CONTROLLER_BLOCK.get());
        var pos = h.absolutePos(relative); var p = player(h, pos);
        var c = (ControllerBlockEntity) h.getLevel().getBlockEntity(pos);
        c.setItem(27, new ItemStack(ModContent.EFFICIENCY_UPGRADE.get(), 5)); c.energy.load(123_456);
        var anchor = LinkAnchors.get(h.getLevel()).bind(h.getLevel(), pos);
        for (var expected : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) {
            click(p, pos, false, InteractionHand.MAIN_HAND);
            h.assertTrue(h.getLevel().getBlockState(pos).getValue(HorizontalMachineBlock.FACING) == expected, "One click rotates 90 degrees");
            h.assertTrue(h.getLevel().getBlockEntity(pos) == c && c.energy.stored() == 123_456 && c.getItem(27).getCount() == 5,
                    "Rotation preserves BE, RF and upgrades");
            h.assertTrue(LinkAnchors.get(h.getLevel()).valid(h.getLevel(), pos, anchor.id()), "Rotation preserves target identity");
        }
        h.setBlock(relative, ModContent.GENERATOR_BLOCK.get());
        var g = (FuelGeneratorBlockEntity) h.getLevel().getBlockEntity(pos);
        g.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        FuelGeneratorBlockEntity.tick(h.getLevel(), pos, g.getBlockState(), g);
        int energy = g.energy.stored(), remaining = g.remaining();
        click(p, pos, false, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockEntity(pos) == g && g.remaining() == remaining && g.energy.stored() == energy
                && g.getItem(0).is(Items.BUCKET), "Generator rotation preserves RF, burning fuel and bucket");
        var mirrored = g.getBlockState().mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
        h.assertTrue(mirrored.getValue(HorizontalMachineBlock.FACING) == Direction.WEST, "Structure mirroring transforms facing");
        h.succeed();
    }
    private static void dismantling(GameTestHelper h) {
        var rel = new BlockPos(1, 1, 1); h.setBlock(rel, ModContent.CONTROLLER_BLOCK.get());
        var pos = h.absolutePos(rel); var p = player(h, pos);
        var c = (ControllerBlockEntity) h.getLevel().getBlockEntity(pos);
        c.setItem(27, new ItemStack(ModContent.EXPANSION_MATRIX.get(), 2));
        c.setItem(28, new ItemStack(ModContent.RANGE_EXTENDER.get(), 4));
        c.setItem(29, new ItemStack(ModContent.SPEED_BOOSTER.get(), 4));
        c.setItem(30, new ItemStack(ModContent.EFFICIENCY_UPGRADE.get(), 5));
        var targetRel = new BlockPos(1, 1, 4); h.setBlock(targetRel, Blocks.FURNACE);
        var linked = link(h, h.absolutePos(targetRel));
        for (int i = 0; i < 27; i++) c.setItem(i, linked.copy());
        h.assertTrue(c.removeItem(27, 2).isEmpty(), "Occupied expansion rows cannot normally lose their upgrade");
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.WRENCH.get()));
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pos).isAir(), "Survival wrench dismantles controller");
        h.assertTrue(drops(h, pos, ModContent.CONTROLLER_ITEM.get()) == 1, "Exactly one controller, even with a full player inventory");
        h.assertTrue(drops(h, pos, ModContent.TARGET_LINK.get()) == 27 && drops(h, pos, ModContent.EXPANSION_MATRIX.get()) == 2
                && drops(h, pos, ModContent.RANGE_EXTENDER.get()) == 4 && drops(h, pos, ModContent.SPEED_BOOSTER.get()) == 4
                && drops(h, pos, ModContent.EFFICIENCY_UPGRADE.get()) == 5, "Every link and upgrade drops once, including locked expansion rows");
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(drops(h, pos, ModContent.CONTROLLER_ITEM.get()) == 1, "Repeated use cannot duplicate the machine");
        var gRel = new BlockPos(5, 1, 1); h.setBlock(gRel, ModContent.GENERATOR_BLOCK.get());
        var gp = h.absolutePos(gRel);
        h.assertTrue(h.getBounds().contains(Vec3.atCenterOf(gp)), "Offhand fixture cannot overlap neighboring tests");
        p.setPos(gp.getX() + .5, gp.getY(), gp.getZ() + .5);
        var g = (FuelGeneratorBlockEntity) h.getLevel().getBlockEntity(gp); g.setItem(0, new ItemStack(Items.BUCKET));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModContent.WRENCH.get()));
        click(p, gp, true, InteractionHand.OFF_HAND);
        h.assertTrue(h.getLevel().getBlockState(gp).isAir(), "Offhand dismantling actually removes generator: " + h.getLevel().getBlockState(gp));
        h.assertTrue(drops(h, gp, ModContent.GENERATOR_ITEM.get()) == 1 && drops(h, gp, Items.BUCKET) == 1,
                "Offhand dismantling drops: generators=" + drops(h, gp, ModContent.GENERATOR_ITEM.get()) + ", buckets=" + drops(h, gp, Items.BUCKET));
        var foreign = new BlockPos(5, 1, 4); h.setBlock(foreign, Blocks.FURNACE);
        click(p, h.absolutePos(foreign), true, InteractionHand.OFF_HAND);
        h.assertTrue(h.getBlockState(foreign).is(Blocks.FURNACE), "Foreign blocks cannot be dismantled by this wrench");
        h.succeed();
    }
    private static void breakProtection(GameTestHelper h) {
        var rel = new BlockPos(1, 1, 1); h.setBlock(rel, ModContent.CONTROLLER_BLOCK.get());
        var pos = h.absolutePos(rel); var p = player(h, pos);
        var c = (ControllerBlockEntity) h.getLevel().getBlockEntity(pos);
        c.setItem(27, new ItemStack(ModContent.EFFICIENCY_UPGRADE.get(), 5)); c.energy.load(1234);
        Consumer<BreakBlockEvent> cancel = e -> { if (e.getLevel() == h.getLevel() && e.getPos().equals(pos)) e.setCanceled(true); };
        NeoForge.EVENT_BUS.addListener(cancel);
        try {
            click(p, pos, true, InteractionHand.MAIN_HAND);
            h.assertTrue(h.getLevel().getBlockEntity(pos) == c && c.energy.stored() == 1234 && c.getItem(27).getCount() == 5,
                    "Canceled break leaves the machine and all its state untouched");
            h.assertTrue(drops(h, pos, ModContent.CONTROLLER_ITEM.get()) == 0, "Canceled break has no block drop");
            h.setBlock(rel, ModContent.PROTECTOR_BLOCK.get());
            var m = attach(h, pos, p.getUUID(), 7);
            ModuleInteractions.configure(p, new ModulePackets.Edit(pos, m.id(), 1, 1, 0, true));
            h.assertTrue(h.getLevel().getBlockState(pos).is(ModContent.PROTECTOR_BLOCK.get())
                    && AcceleratorModules.get(h.getLevel()).at(pos).id().equals(m.id()), "Protector packet removal honors break protection too");
            h.assertTrue(drops(h, pos, ModContent.PROTECTOR_ITEM.get()) == 0, "Denied protector removal cannot mint an item");
        } finally { NeoForge.EVENT_BUS.unregister(cancel); }
        h.succeed();
    }
    private static void modulePriority(GameTestHelper h) {
        var rel = new BlockPos(1, 1, 1); h.setBlock(rel, ModContent.CONTROLLER_BLOCK.get());
        var pos = h.absolutePos(rel); var p = player(h, pos);
        var m = attach(h, pos, UUID.randomUUID(), 0);
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pos).is(ModContent.CONTROLLER_BLOCK.get())
                && AcceleratorModules.get(h.getLevel()).at(pos).id().equals(m.id()), "Another owner cannot remove an attachment or bypass it to dismantle the host");
        attach(h, pos, p.getUUID(), 0);
        click(p, pos, false, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pos).getValue(HorizontalMachineBlock.FACING) == Direction.NORTH, "Module editor takes priority over rotation");
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pos).is(ModContent.CONTROLLER_BLOCK.get())
                && AcceleratorModules.get(h.getLevel()).at(pos) == null, "First sneak-use removes only the attachment");
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pos).isAir(), "Second sneak-use dismantles the host");
        var protectorRel = new BlockPos(5, 1, 1); h.setBlock(protectorRel, ModContent.PROTECTOR_BLOCK.get());
        var pp = h.absolutePos(protectorRel); p.setPos(pp.getX() + .5, pp.getY(), pp.getZ() + .5);
        attach(h, pp, p.getUUID(), 7);
        click(p, pp, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getLevel().getBlockState(pp).isAir() && AcceleratorModules.get(h.getLevel()).at(pp) == null
                && drops(h, pp, ModContent.PROTECTOR_ITEM.get()) == 1, "Protector returns one item and clears its saved protection");
        h.succeed();
    }
    private static void permissions(GameTestHelper h) {
        var rel = new BlockPos(1, 1, 1); h.setBlock(rel, ModContent.GENERATOR_BLOCK.get());
        var pos = h.absolutePos(rel); var p = player(h, pos);
        p.getAbilities().mayBuild = false; click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getBlockState(rel).is(ModContent.GENERATOR_BLOCK.get()), "No-build permission prevents dismantling");
        p.getAbilities().mayBuild = true; p.setPos(pos.getX() + 100, pos.getY(), pos.getZ());
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getBlockState(rel).is(ModContent.GENERATOR_BLOCK.get()), "Out-of-reach interaction is rejected");
        p.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5); p.setGameMode(GameType.SPECTATOR);
        click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getBlockState(rel).is(ModContent.GENERATOR_BLOCK.get()), "Spectators cannot dismantle");
        p.setGameMode(GameType.CREATIVE); click(p, pos, true, InteractionHand.MAIN_HAND);
        h.assertTrue(h.getBlockState(rel).isAir() && drops(h, pos, ModContent.GENERATOR_ITEM.get()) == 0, "Creative follows vanilla no-machine-drop semantics");
        h.succeed();
    }
}
