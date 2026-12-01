package dev.friendlylibrary.tests;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.friendlylibrary.FriendlyLibrary;
import dev.friendlylibrary.content.LibraryBlockEntity;
import dev.friendlylibrary.content.LibraryMenu;
import dev.friendlylibrary.network.LibraryPackets;
import dev.friendlylibrary.content.LibraryStock;
import dev.friendlylibrary.content.ModContent;
import dev.friendlylibrary.content.Selection;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(FriendlyLibrary.ID)
public final class LibraryGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, FriendlyLibrary.ID);
    private static final String[] NAMES = {"deposit_decomposes", "selection_respects_max_and_stock",
            "selection_respects_registry_compat", "book_has_selection_and_repair_cost", "debit_and_clamp",
            "over_max_deposit_credits_but_caps", "unknown_enchantment_preserved",
            "place_and_save", "drop_keeps_stock", "shape_matches_model", "recipe_present",
            "deposit_handler_transactional", "hopper_feeds_library",
            "menu_compose_and_take", "menu_deposit_slot", "selection_clamps_when_stock_drops",
            "take_refused_when_unaffordable", "shift_take_full_inventory_no_debit", "adjust_unknown_id_ignored",
            "sync_round_trip_and_apply", "adjust_after_stock_drop_clamps", "creative_break_keeps_stock"};

    public LibraryGameTests(IEventBus bus) {
        if (!Boolean.getBoolean("friendlylibrary.gameTests")) return;
        FUNCTIONS.register("deposit_decomposes", () -> LibraryGameTests::depositDecomposes);
        FUNCTIONS.register("selection_respects_max_and_stock", () -> LibraryGameTests::maxAndStock);
        FUNCTIONS.register("selection_respects_registry_compat", () -> LibraryGameTests::compat);
        FUNCTIONS.register("book_has_selection_and_repair_cost", () -> LibraryGameTests::book);
        FUNCTIONS.register("debit_and_clamp", () -> LibraryGameTests::debitAndClamp);
        FUNCTIONS.register("over_max_deposit_credits_but_caps", () -> LibraryGameTests::overMax);
        FUNCTIONS.register("unknown_enchantment_preserved", () -> LibraryGameTests::unknown);
        FUNCTIONS.register("place_and_save", () -> LibraryGameTests::placeAndSave);
        FUNCTIONS.register("drop_keeps_stock", () -> LibraryGameTests::dropKeepsStock);
        FUNCTIONS.register("shape_matches_model", () -> LibraryGameTests::shapeMatchesModel);
        FUNCTIONS.register("recipe_present", () -> LibraryGameTests::recipePresent);
        FUNCTIONS.register("deposit_handler_transactional", () -> LibraryGameTests::handlerTransactional);
        FUNCTIONS.register("hopper_feeds_library", () -> LibraryGameTests::hopperFeeds);
        FUNCTIONS.register("menu_compose_and_take", () -> LibraryGameTests::menuComposeAndTake);
        FUNCTIONS.register("menu_deposit_slot", () -> LibraryGameTests::menuDepositSlot);
        FUNCTIONS.register("selection_clamps_when_stock_drops", () -> LibraryGameTests::selectionClamps);
        FUNCTIONS.register("take_refused_when_unaffordable", () -> LibraryGameTests::takeRefused);
        FUNCTIONS.register("shift_take_full_inventory_no_debit", () -> LibraryGameTests::shiftTakeFull);
        FUNCTIONS.register("adjust_unknown_id_ignored", () -> LibraryGameTests::adjustUnknown);
        FUNCTIONS.register("sync_round_trip_and_apply", () -> LibraryGameTests::syncRoundTrip);
        FUNCTIONS.register("adjust_after_stock_drop_clamps", () -> LibraryGameTests::adjustAfterDropClamps);
        FUNCTIONS.register("creative_break_keeps_stock", () -> LibraryGameTests::creativeBreak);
        FUNCTIONS.register(bus);
        bus.addListener(LibraryGameTests::register);
    }

    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath(FriendlyLibrary.ID, name); }

    private static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(id("library_tests"));
        for (String name : NAMES) {
            var data = new TestData<>(environment, id("empty_fixture"), 100, 1, true, Rotation.NONE, false, 1, 1, true, 0);
            event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)), data));
        }
    }

    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemEnchantments one(Holder<Enchantment> e, int level) {
        var m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        m.set(e, level);
        return m.toImmutable();
    }

    private static ItemEnchantments two(Holder<Enchantment> a, int la, Holder<Enchantment> b, int lb) {
        var m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        m.set(a, la); m.set(b, lb);
        return m.toImmutable();
    }

    private static ItemEnchantments three(Holder<Enchantment> a, int la, Holder<Enchantment> b, int lb, Holder<Enchantment> c, int lc) {
        var m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        m.set(a, la); m.set(b, lb); m.set(c, lc);
        return m.toImmutable();
    }

    private static LibraryStock stockOf(Holder<Enchantment> e, int level) { return LibraryStock.EMPTY.deposit(one(e, level)); }

    private static void depositDecomposes(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var unb = ench(h, Enchantments.UNBREAKING);
        var s = LibraryStock.EMPTY.deposit(two(sharp, 3, unb, 2));
        h.assertTrue(s.points(LibraryStock.id(sharp)) == 4 && s.points(LibraryStock.id(unb)) == 2, "III=4, II=2 points");
        s = s.deposit(one(sharp, 3));
        h.assertTrue(s.points(LibraryStock.id(sharp)) == 8, "Second deposit adds up to 8");
        h.succeed();
    }

    private static void maxAndStock(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var mending = ench(h, Enchantments.MENDING);
        // 15 = 8 + 4 + 2 + 1 (levels IV, III, II, I)
        var s15 = stockOf(sharp, 4).deposit(one(sharp, 3)).deposit(one(sharp, 2)).deposit(one(sharp, 1));
        h.assertTrue(s15.points(LibraryStock.id(sharp)) == 15, "Stock is 15");
        var sel = new Selection();
        for (int i = 0; i < 4; i++) h.assertTrue(sel.increment(sharp, s15), "Increment " + (i + 1));
        h.assertTrue(!sel.increment(sharp, s15), "5th fails with stock 15");
        h.assertTrue(sel.levels().get(sharp) == 4, "Stuck at IV");
        // 37 = 16 + 16 + 4 + 1 (V, V, III, I)
        var s37 = stockOf(sharp, 5).deposit(one(sharp, 5)).deposit(one(sharp, 3)).deposit(one(sharp, 1));
        h.assertTrue(s37.points(LibraryStock.id(sharp)) == 37, "Stock is 37");
        sel.clear();
        for (int i = 0; i < 5; i++) h.assertTrue(sel.increment(sharp, s37), "V increment " + (i + 1));
        h.assertTrue(!sel.increment(sharp, s37), "6th fails: registered max is 5");
        var sm = stockOf(mending, 2).deposit(one(mending, 1));
        h.assertTrue(sm.points(LibraryStock.id(mending)) == 3, "Mending stock 3");
        var sel2 = new Selection();
        h.assertTrue(sel2.increment(mending, sm), "Mending I ok");
        h.assertTrue(!sel2.increment(mending, sm), "Mending II fails (max 1)");
        h.succeed();
    }

    private static void compat(GameTestHelper h) {
        var fortune = ench(h, Enchantments.FORTUNE); var silk = ench(h, Enchantments.SILK_TOUCH);
        var stock = LibraryStock.EMPTY.deposit(two(fortune, 3, silk, 1));
        var sel = new Selection();
        h.assertTrue(sel.increment(fortune, stock), "Fortune selectable");
        h.assertTrue(!sel.increment(silk, stock), "Silk Touch rejected next to Fortune");
        h.assertTrue(!sel.isSelectable(silk, stock), "Silk Touch greyed out");
        h.succeed();
    }

    private static void book(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var unb = ench(h, Enchantments.UNBREAKING); var mending = ench(h, Enchantments.MENDING);
        var stock = LibraryStock.EMPTY.deposit(three(sharp, 5, unb, 3, mending, 1));
        var sel = new Selection();
        for (int i = 0; i < 5; i++) sel.increment(sharp, stock);
        for (int i = 0; i < 3; i++) sel.increment(unb, stock);
        sel.increment(mending, stock);
        ItemStack book = sel.toBook();
        h.assertTrue(book.is(Items.ENCHANTED_BOOK), "Output is an enchanted book");
        var stored = book.get(DataComponents.STORED_ENCHANTMENTS);
        h.assertTrue(stored != null && stored.getLevel(sharp) == 5 && stored.getLevel(unb) == 3 && stored.getLevel(mending) == 1, "Stored enchantments match");
        h.assertTrue(book.getOrDefault(DataComponents.REPAIR_COST, 0) == 31, "Repair cost 31");
        h.assertTrue(new Selection().toBook().isEmpty(), "Empty selection gives empty stack");
        h.succeed();
    }

    private static void debitAndClamp(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var sel = new Selection(); var s16 = stockOf(sharp, 5);
        for (int i = 0; i < 5; i++) sel.increment(sharp, s16);
        h.assertTrue(s16.canAfford(sel), "Affordable");
        h.assertTrue(s16.debit(sel).points(LibraryStock.id(sharp)) == 0, "Debit empties stock");
        var s8 = stockOf(sharp, 4);
        h.assertTrue(!s8.canAfford(sel), "Not affordable with 8");
        boolean threw = false;
        try { s8.debit(sel); } catch (IllegalStateException ex) { threw = true; }
        h.assertTrue(threw, "Debit throws when unaffordable");
        h.assertTrue(sel.clampTo(s8) && sel.levels().get(sharp) == 4, "Clamp lowers to IV");
        h.assertTrue(!sel.clampTo(s8), "Second clamp changes nothing");
        h.succeed();
    }

    private static void overMax(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var stock = stockOf(sharp, 10);
        h.assertTrue(stock.points(LibraryStock.id(sharp)) == 512, "Level X credits 512");
        var sel = new Selection();
        int ok = 0;
        while (sel.increment(sharp, stock)) ok++;
        h.assertTrue(ok == 5, "Stops at registered max V, got " + ok);
        h.succeed();
    }

    private static void unknown(GameTestHelper h) {
        var json = JsonParser.parseString("{\"othermod:ghost\":7}");
        var stock = LibraryStock.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        var ghost = Identifier.parse("othermod:ghost");
        h.assertTrue(stock.points(ghost) == 7, "Ghost decoded");
        h.assertTrue(LibraryStock.CODEC.encodeStart(JsonOps.INSTANCE, stock).getOrThrow().equals(json), "Re-encodes identically");
        var sharp = ench(h, Enchantments.SHARPNESS);
        var after = stock.deposit(one(sharp, 1));
        h.assertTrue(after.points(ghost) == 7 && after.points(LibraryStock.id(sharp)) == 1, "Ghost survives deposit");
        h.succeed();
    }

    private static final net.minecraft.core.BlockPos POS = new net.minecraft.core.BlockPos(0, 1, 0);

    private static LibraryBlockEntity place(GameTestHelper h, LibraryStock stock) {
        h.setBlock(POS, ModContent.LIBRARY_BLOCK.get());
        var be = h.getBlockEntity(POS, LibraryBlockEntity.class);
        be.setStock(stock);
        return be;
    }

    private static void placeAndSave(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var stock = stockOf(sharp, 5).deposit(one(sharp, 5)).deposit(one(sharp, 3)).deposit(one(sharp, 1));
        var be = place(h, stock);
        int v = be.version();
        be.setStock(stock);
        h.assertTrue(be.version() == v + 1, "setStock bumps version");
        var tag = be.saveWithFullMetadata(h.getLevel().registryAccess());
        var copy = new LibraryBlockEntity(h.absolutePos(POS), be.getBlockState());
        copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
        h.assertTrue(copy.stock().points(LibraryStock.id(sharp)) == 37, "Stock reloaded: " + copy.stock().entries());
        h.assertTrue(LibraryBlockEntity.isDepositable(sel(h)), "Enchanted book is depositable");
        h.assertTrue(!LibraryBlockEntity.isDepositable(new ItemStack(Items.BOOK)), "Plain book is not");
        h.succeed();
    }

    private static ItemStack sel(GameTestHelper h) {
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, one(ench(h, Enchantments.SHARPNESS), 2));
        return book;
    }

    private static void dropKeepsStock(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var stock = stockOf(sharp, 5).deposit(one(sharp, 5)).deposit(one(sharp, 3)).deposit(one(sharp, 1));
        var be = place(h, stock);
        var drops = net.minecraft.world.level.block.Block.getDrops(be.getBlockState(), h.getLevel(), h.absolutePos(POS), be);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModContent.LIBRARY_ITEM.get()), "One library item dropped: " + drops);
        var dropped = drops.get(0).get(ModContent.STOCK.get());
        h.assertTrue(stock.equals(dropped) || (dropped != null && dropped.entries().equals(stock.entries())), "Drop carries the stock");
        h.setBlock(POS, net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(POS, ModContent.LIBRARY_BLOCK.get());
        var fresh = h.getBlockEntity(POS, LibraryBlockEntity.class);
        h.assertTrue(fresh.stock().isEmpty(), "Fresh block starts empty");
        fresh.applyComponentsFromItemStack(drops.get(0));
        h.assertTrue(fresh.stock().entries().equals(stock.entries()), "Stock restored from item");
        h.succeed();
    }

    private static void creativeBreak(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var stock = stockOf(sharp, 5);
        var be = place(h, stock);
        var p = player(h);
        p.getAbilities().instabuild = true;
        var abs = h.absolutePos(POS);
        var state = h.getLevel().getBlockState(abs);
        state.getBlock().playerWillDestroy(h.getLevel(), abs, state, p);
        var items = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(abs).inflate(2));
        h.assertTrue(items.stream().anyMatch(e -> e.getItem().is(ModContent.LIBRARY_ITEM.get())
                && stock.entries().equals(e.getItem().getOrDefault(ModContent.STOCK.get(), LibraryStock.EMPTY).entries())),
                "Creative break dropped the library with its stock: " + items);
        h.succeed();
    }

    private static void shapeMatchesModel(GameTestHelper h) {
        var shape = ModContent.LIBRARY_BLOCK.get().defaultBlockState().getShape(h.getLevel(), h.absolutePos(POS));
        h.assertTrue(shape.bounds().maxY > 1.1, "Mini bookshelf rises above the base");
        h.assertTrue(containsPoint(shape, 0.5, 0.7, 0.5), "Contains the mini bookshelf");
        h.assertTrue(!containsPoint(shape, 0.1, 0.9, 0.1), "No block above the base corner");
        h.assertTrue(containsPoint(shape, 0.1, 0.5, 0.1), "Base covers the corner");
        var state = ModContent.LIBRARY_BLOCK.get().defaultBlockState();
        h.assertTrue(state.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE), "Dragon immune");
        h.assertTrue(state.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE), "Wither immune");
        h.succeed();
    }

    private static boolean containsPoint(net.minecraft.world.phys.shapes.VoxelShape shape, double x, double y, double z) {
        for (var box : shape.toAabbs()) if (box.contains(x, y, z)) return true;
        return false;
    }

    private static void recipePresent(GameTestHelper h) {
        var key = ResourceKey.create(Registries.RECIPE, id("friendly_enchanting_library"));
        var holder = h.getLevel().getServer().getRecipeManager().byKey(key);
        h.assertTrue(holder.isPresent(), "Recipe registered");
        var items = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) items.add(new ItemStack(i == 4 ? Items.NETHERITE_INGOT : Items.BOOKSHELF));
        var recipe = (net.minecraft.world.item.crafting.ShapedRecipe) holder.get().value();
        var result = recipe.assemble(net.minecraft.world.item.crafting.CraftingInput.of(3, 3, items));
        h.assertTrue(result.is(ModContent.LIBRARY_ITEM.get()), "Recipe result is the library: " + result);
        h.succeed();
    }

    private static void handlerTransactional(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var be = place(h, LibraryStock.EMPTY);
        var handler = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, h.absolutePos(POS), null);
        h.assertTrue(handler != null, "Item capability present");
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, one(sharp, 3));
        var res = net.neoforged.neoforge.transfer.item.ItemResource.of(book);
        int v = be.version();
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            h.assertTrue(handler.insert(res, 1, tx) == 1, "Insert accepted");
        }
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 0 && be.version() == v, "Aborted insert leaves stock and version");
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            h.assertTrue(handler.insert(res, 1, tx) == 1, "Insert accepted again");
            tx.commit();
        }
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 4, "Committed insert credits 4");
        h.assertTrue(be.version() == v + 1, "Version bumped once: " + (be.version() - v));
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            h.assertTrue(handler.insert(net.neoforged.neoforge.transfer.item.ItemResource.of(Items.DIAMOND), 1, tx) == 0, "Diamond refused");
            h.assertTrue(handler.insert(net.neoforged.neoforge.transfer.item.ItemResource.of(Items.BOOK), 1, tx) == 0, "Plain book refused");
            tx.commit();
        }
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 4, "Refused items change nothing");
        h.succeed();
    }

    private static void hopperFeeds(GameTestHelper h) {
        var mending = ench(h, Enchantments.MENDING);
        var be = place(h, LibraryStock.EMPTY);
        var hopperPos = POS.above();
        h.setBlock(hopperPos, net.minecraft.world.level.block.Blocks.HOPPER);
        var hopper = h.getBlockEntity(hopperPos, net.minecraft.world.level.block.entity.HopperBlockEntity.class);
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, one(mending, 1));
        hopper.setItem(0, book);
        h.succeedWhen(() -> {
            h.assertTrue(be.stock().points(LibraryStock.id(mending)) == 1, "Mending credited");
            h.assertTrue(hopper.isEmpty(), "Hopper emptied");
        });
    }
    // ---- Task 5: menu + network ----

    private static net.neoforged.neoforge.common.util.FakePlayer player(GameTestHelper h) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "library-ui-test"));
    }

    private static Identifier key(ResourceKey<Enchantment> k) { return k.identifier(); }

    private static ItemEnchantments stored(ItemStack stack) {
        return stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    private static LibraryStock sharp37unb6(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var unb = ench(h, Enchantments.UNBREAKING);
        return stockOf(sharp, 5).deposit(one(sharp, 5)).deposit(one(sharp, 3)).deposit(one(sharp, 1))
                .deposit(one(unb, 3)).deposit(one(unb, 2));
    }

    private static void menuComposeAndTake(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var unb = ench(h, Enchantments.UNBREAKING);
        var be = place(h, sharp37unb6(h));
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 37 && be.stock().points(LibraryStock.id(unb)) == 6, "Stock 37 / 6");
        var p = player(h);
        var menu = new LibraryMenu(7, p.getInventory(), be);
        h.assertTrue(menu.slots.size() == 38, "Deposit + output + 36 player slots: " + menu.slots.size());
        for (int i = 0; i < 3; i++) h.assertTrue(menu.adjust(key(Enchantments.SHARPNESS), true), "Sharpness up " + i);
        for (int i = 0; i < 2; i++) h.assertTrue(menu.adjust(key(Enchantments.UNBREAKING), true), "Unbreaking up " + i);
        ItemStack out = menu.getSlot(1).getItem();
        h.assertTrue(out.is(Items.ENCHANTED_BOOK), "Output is a book: " + out);
        h.assertTrue(stored(out).getLevel(sharp) == 3 && stored(out).getLevel(unb) == 2 && stored(out).size() == 2, "Sharpness III + Unbreaking II");
        h.assertTrue(out.getOrDefault(DataComponents.REPAIR_COST, 0) == 7, "Repair cost 7");
        h.assertTrue(menu.getSlot(1).mayPickup(p), "Affordable book can be picked up");
        h.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.ENCHANTED_BOOK)), "Nothing can be placed in the output");
        var taken = menu.getSlot(1).remove(1);
        menu.getSlot(1).onTake(p, taken);
        h.assertTrue(!taken.isEmpty() && stored(taken).getLevel(sharp) == 3, "Taken book kept its enchantments");
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 33 && be.stock().points(LibraryStock.id(unb)) == 4,
                "Stock debited to 33 / 4: " + be.stock());
        h.assertTrue(menu.getSlot(1).getItem().isEmpty(), "Output emptied");
        h.assertTrue(!menu.adjust(key(Enchantments.SHARPNESS), false), "Selection empty (nothing to decrement)");
        // Shift-click take into an empty inventory debits exactly once.
        menu.adjust(key(Enchantments.MENDING), true);
        h.assertTrue(menu.getSlot(1).getItem().isEmpty(), "No Mending in stock: nothing selected");
        menu.adjust(key(Enchantments.SHARPNESS), true);
        var moved = menu.quickMoveStack(p, 1);
        h.assertTrue(!moved.isEmpty() && be.stock().points(LibraryStock.id(sharp)) == 32, "Shift-take debits once: " + be.stock());
        h.assertTrue(p.getInventory().countItem(Items.ENCHANTED_BOOK) == 1, "Book landed in inventory");
        h.assertTrue(menu.getSlot(1).getItem().isEmpty(), "Output empty after shift-take");
        // Vanilla click path also debits once.
        menu.adjust(key(Enchantments.SHARPNESS), true);
        menu.clicked(1, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, p);
        h.assertTrue(menu.getCarried().is(Items.ENCHANTED_BOOK) && be.stock().points(LibraryStock.id(sharp)) == 31, "Click-take debits once: " + be.stock());
        menu.setCarried(ItemStack.EMPTY);
        menu.removed(p);
        h.succeed();
    }

    private static void menuDepositSlot(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var be = place(h, LibraryStock.EMPTY);
        var p = player(h);
        var menu = new LibraryMenu(8, p.getInventory(), be);
        var slot = menu.getSlot(0);
        h.assertTrue(!slot.mayPlace(new ItemStack(Items.DIAMOND)), "Diamond refused");
        h.assertTrue(!slot.mayPlace(new ItemStack(Items.BOOK)), "Plain book refused");
        h.assertTrue(slot.mayPlace(sel(h)), "Enchanted book accepted");
        slot.setByPlayer(sel(h));
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 2, "Sharpness II credited 2: " + be.stock());
        h.assertTrue(!slot.hasItem(), "Deposit slot emptied");
        // Shift-click from the hotbar (menu index 29 = hotbar 0).
        p.getInventory().setItem(0, sel(h));
        menu.quickMoveStack(p, 29);
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 4 && p.getInventory().getItem(0).isEmpty() && !slot.hasItem(),
                "Shift-click deposit credited and consumed: " + be.stock());
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
        menu.quickMoveStack(p, 29);
        h.assertTrue(!slot.hasItem() && be.stock().points(LibraryStock.id(sharp)) == 4, "Diamond never enters the deposit slot");
        menu.removed(p);
        h.succeed();
    }

    private static void selectionClamps(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var be = place(h, stockOf(sharp, 5));
        var p = player(h);
        var a = new LibraryMenu(9, p.getInventory(), be);
        var b = new LibraryMenu(10, p.getInventory(), be);
        for (int i = 0; i < 5; i++) h.assertTrue(a.adjust(key(Enchantments.SHARPNESS), true), "A up " + i);
        for (int i = 0; i < 3; i++) h.assertTrue(b.adjust(key(Enchantments.SHARPNESS), true), "B up " + i);
        h.assertTrue(stored(a.getSlot(1).getItem()).getLevel(sharp) == 5, "A shows Sharpness V");
        be.setStock(stockOf(sharp, 4));
        a.broadcastChanges();
        b.broadcastChanges();
        h.assertTrue(stored(a.getSlot(1).getItem()).getLevel(sharp) == 4, "A clamped to IV: " + a.getSlot(1).getItem());
        h.assertTrue(a.getSlot(1).getItem().getOrDefault(DataComponents.REPAIR_COST, 0) == 7, "Repair cost follows the clamp (V=15 -> IV=7)");
        h.assertTrue(stored(b.getSlot(1).getItem()).getLevel(sharp) == 3, "B unchanged at III");
        a.removed(p); b.removed(p);
        h.succeed();
    }

    private static void takeRefused(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var be = place(h, stockOf(sharp, 5));
        var p = player(h);
        var menu = new LibraryMenu(11, p.getInventory(), be);
        for (int i = 0; i < 5; i++) menu.adjust(key(Enchantments.SHARPNESS), true);
        be.setStock(stockOf(sharp, 4));
        var slot = menu.getSlot(1);
        h.assertTrue(!slot.mayPickup(p), "Unaffordable book cannot be picked up");
        menu.clicked(1, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, p);
        h.assertTrue(menu.getCarried().isEmpty() && be.stock().points(LibraryStock.id(sharp)) == 8, "Click refused, no debit");
        h.assertTrue(menu.quickMoveStack(p, 1).isEmpty() && p.getInventory().countItem(Items.ENCHANTED_BOOK) == 0, "Shift-click refused");
        menu.clicked(1, 0, net.minecraft.world.inventory.ContainerInput.SWAP, p);
        h.assertTrue(p.getInventory().getItem(0).isEmpty(), "Hotbar swap refused");
        // Safeguard: even if onTake is reached while unaffordable, the handed-out stack is voided and nothing is debited.
        var forced = slot.getItem().copy();
        slot.onTake(p, forced);
        h.assertTrue(forced.isEmpty(), "Forced take voids the book");
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 8, "Forced take debits nothing: " + be.stock());
        menu.removed(p);
        h.succeed();
    }

    private static void shiftTakeFull(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var be = place(h, stockOf(sharp, 5));
        var p = player(h);
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        var menu = new LibraryMenu(12, p.getInventory(), be);
        menu.adjust(key(Enchantments.SHARPNESS), true);
        h.assertTrue(menu.quickMoveStack(p, 1).isEmpty(), "Nothing moved");
        h.assertTrue(be.stock().points(LibraryStock.id(sharp)) == 16, "Stock unchanged: " + be.stock());
        h.assertTrue(stored(menu.getSlot(1).getItem()).getLevel(sharp) == 1, "Book still in output");
        h.assertTrue(p.getInventory().countItem(Items.ENCHANTED_BOOK) == 0, "No book in inventory");
        menu.removed(p);
        h.succeed();
    }

    private static void adjustUnknown(GameTestHelper h) {
        var be = place(h, LibraryStock.EMPTY);
        var p = player(h);
        var menu = new LibraryMenu(13, p.getInventory(), be);
        h.assertTrue(!menu.adjust(Identifier.parse("othermod:ghost"), true), "Unknown id ignored");
        h.assertTrue(!menu.adjust(Identifier.parse("othermod:ghost"), false), "Unknown id ignored (down)");
        h.assertTrue(menu.getSlot(1).getItem().isEmpty(), "Output still empty");
        menu.removed(p);
        h.succeed();
    }

    private static void adjustAfterDropClamps(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS); var unb = ench(h, Enchantments.UNBREAKING);
        var be = place(h, stockOf(sharp, 5).deposit(one(unb, 3)));
        var p = player(h);
        var menu = new LibraryMenu(14, p.getInventory(), be);
        for (int i = 0; i < 5; i++) h.assertTrue(menu.adjust(key(Enchantments.SHARPNESS), true), "Sharpness up " + i);
        menu.broadcastChanges();
        // Another viewer's take lowers Sharpness to 8; this menu's Adjust arrives before its broadcastChanges.
        be.setStock(stockOf(sharp, 4).deposit(one(unb, 3)));
        h.assertTrue(menu.adjust(key(Enchantments.UNBREAKING), true), "Unbreaking up");
        menu.broadcastChanges();
        var out = menu.getSlot(1).getItem();
        h.assertTrue(stored(out).getLevel(sharp) == 4, "Sharpness clamped to IV: " + out);
        h.assertTrue(stored(out).getLevel(unb) == 1, "Unbreaking I kept");
        h.assertTrue(menu.getSlot(1).mayPickup(p), "Clamped book is takeable");
        menu.removed(p);
        h.succeed();
    }

    private static void syncRoundTrip(GameTestHelper h) {
        var sel = new java.util.LinkedHashMap<Identifier, Integer>();
        sel.put(key(Enchantments.UNBREAKING), 2);
        sel.put(key(Enchantments.SHARPNESS), 3);
        var sync = new LibraryPackets.Sync(5, sharp37unb6(h), sel);
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
        LibraryPackets.Sync.CODEC.encode(buf, sync);
        var back = LibraryPackets.Sync.CODEC.decode(buf);
        h.assertTrue(back.menuId() == 5 && back.stock().equals(sync.stock()), "Sync round-trips");
        h.assertTrue(new java.util.ArrayList<>(back.selection().keySet()).equals(new java.util.ArrayList<>(sel.keySet())), "Selection order preserved");
        var adjust = new LibraryPackets.Adjust(5, key(Enchantments.SHARPNESS), true);
        LibraryPackets.Adjust.CODEC.encode(buf, adjust);
        h.assertTrue(LibraryPackets.Adjust.CODEC.decode(buf).equals(adjust), "Adjust round-trips");
        var p = player(h);
        var client = new LibraryMenu(5, p.getInventory(), h.absolutePos(POS));
        h.assertTrue(client.clientStock().isEmpty() && client.clientSelection().isEmpty(), "Client starts empty");
        client.applySync(new LibraryPackets.Sync(99, sharp37unb6(h), sel));
        h.assertTrue(client.clientStock().isEmpty(), "Sync for another menu id ignored");
        client.applySync(back);
        h.assertTrue(client.clientStock().equals(sync.stock()), "Client stock applied");
        h.assertTrue(new java.util.ArrayList<>(client.clientSelection().keySet()).equals(new java.util.ArrayList<>(sel.keySet())), "Client selection order");
        h.succeed();
    }
}
