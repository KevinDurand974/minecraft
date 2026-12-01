# Friendly Enchanting Library Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A NeoForge 26.1.2 mod adding one block that stores enchanted books as per-enchantment points and composes multi-enchantment books from that stock, for free.

**Architecture:** The BlockEntity owns a `LibraryStock` (enchantment id → points), saved in the block and copied to the item when the block is broken. Each open `LibraryMenu` holds that player's server-side `Selection`. Clicks go to the server as `Adjust` packets naming the enchantment by id. The server validates them against the real registry (max level, `Enchantment.areCompatible`), refreshes the output book, and debits points on take. Stock and selection are synced to the client by an S2C packet whenever the stock version changes. Hoppers insert through a transactional `ResourceHandler<ItemResource>`.

**Tech Stack:** Java 25, NeoForge 26.1.2.126, ModDevGradle 2.0.148, JUnit 5 (pure math), NeoForge GameTests (everything touching the registry).

**Spec:** `docs/superpowers/specs/2026-12-01-friendly-enchanting-library-design.md`

## Global Constraints

- Minecraft `26.1.2`, NeoForge `26.1.2.126`, Java 25. `gradle.properties`, `build.gradle` and `settings.gradle` are copied from `Temporal Acceleration/` (including the `gameTest` source set and the `test` JUnit config) and then adapted.
- Project folder `Friendly Enchanting Library/`, mod id `friendly_enchanting_library`, display name `Friendly Enchanting Library`, package `dev.friendlylibrary`, version `0.1.0`.
- Points: level N = `2^(N-1)`. Saturating `long` addition. Selectable level ≤ `min(enchantment max level, 63)`.
- **Never hard-code rules.** Max level = `holder.value().getMaxLevel()`. Compatibility = `Enchantment.areCompatible(a, b)`. Confirm both names with `javap` against the 26.1.2 jar before using them.
- Anvil penalty of an output book: `P = Σ 2^(N-1)`, `d = ceil(log2 P)`, `repair_cost = 2^d − 1`.
- Free: no XP and no blank book. The output is always `minecraft:enchanted_book`.
- Recipe: 8 `minecraft:bookshelf` around 1 `minecraft:netherite_ingot`.
- Block: mined with an axe, hardness 5, blast resistance 1200, keeps its stock when broken.
- Lang files `en_us` and `fr_fr` for every user-visible string.
- Clean compile only: `./gradlew clean build`. A green compile proves nothing about runtime. Gametests and a client QA pass are separate gates.

## Review Focus

1. **Stock drops under an open selection** (another player took a book, or two menus are open): the selection is clamped to what can still be paid, and taking the book is refused if it can't be paid. → test `selection_clamps_when_stock_drops` + `take_refused_when_unaffordable` (Task 5).
2. **Enchantment id no longer registered** (mod removed): the stock loads without a crash, the line is kept in the save, hidden from the list, and not selectable. → test `unknown_enchantment_preserved` (Task 2).
3. **Book above max level deposited** (e.g. Sharpness X from a command): it is credited `2^9` points, and extraction stays capped at the registered max. → test `over_max_deposit_credits_but_caps` (Task 2).
4. **Hopper simulation or aborted transaction**: no credit if the transaction is not committed; anything other than a book with `stored_enchantments` is refused. → test `deposit_handler_transactional` (Task 4).
5. **Shift-click on the output with a full inventory**: no points debited if the book doesn't leave the slot. → test `shift_take_full_inventory_no_debit` (Task 5).

---

## File Structure

```
Friendly Enchanting Library/
  build.gradle, settings.gradle, gradle.properties, gradlew*, gradle/   (copied from Temporal Acceleration)
  README.md
  tools/generate_textures.py
  src/main/templates/META-INF/neoforge.mods.toml
  src/main/java/dev/friendlylibrary/
    FriendlyLibrary.java            @Mod, ID, registers ModContent + LibraryPackets
    rules/EnchantPoints.java        pure math (no Minecraft)
    content/LibraryStock.java       immutable-ish id→points map + codecs
    content/Selection.java          ordered enchant→level selection, validation, book building
    content/ModContent.java         block, BE, item, menu, data component, capability
    content/LibraryBlock.java
    content/LibraryBlockEntity.java
    content/DepositHandler.java     ResourceHandler<ItemResource> + SnapshotJournal
    content/LibraryMenu.java
    network/LibraryPackets.java     Adjust (C2S), Sync (S2C)
    client/FriendlyLibraryClient.java
    client/LibraryScreen.java
  src/main/resources/
    assets/friendly_enchanting_library/{blockstates,models/block,items,textures/block,lang}/...
    data/friendly_enchanting_library/{recipe,loot_table/blocks}/friendly_enchanting_library.json
    data/minecraft/tags/block/mineable/axe.json
  src/test/java/dev/friendlylibrary/rules/EnchantPointsTest.java
  src/gameTest/java/dev/friendlylibrary/tests/LibraryGameTests.java
  src/gameTest/resources/data/friendly_enchanting_library/structure/empty_fixture.nbt   (copy Temporal's wrench_fixture.nbt)
```

Block/item/menu id everywhere: `friendly_enchanting_library`.

---

### Task 1: Project scaffold + points math

**Files:**
- Create: the whole Gradle skeleton (copied from `Temporal Acceleration/`, mixins removed), `neoforge.mods.toml` (no `[[mixins]]`), `FriendlyLibrary.java`, empty `en_us.json` / `fr_fr.json`
- Create: `src/main/java/dev/friendlylibrary/rules/EnchantPoints.java`
- Test: `src/test/java/dev/friendlylibrary/rules/EnchantPointsTest.java`

**Interfaces:**
- Produces:
  - `FriendlyLibrary.ID = "friendly_enchanting_library"`
  - `EnchantPoints.MAX_LEVEL_CAP = 63`
  - `static long points(int level)` — `2^(level-1)`; `level < 1` → 0; `level > 63` → `IllegalArgumentException`
  - `static long addSaturating(long a, long b)`
  - `static int maxAffordableLevel(long stock, int registeredMax)` — highest N ≤ `min(registeredMax, 63)` with `points(N) ≤ stock`, 0 if none
  - `static int repairCost(long totalPoints)` — `2^ceil(log2 P) − 1`, 0 if P ≤ 1, capped at `Integer.MAX_VALUE`

- [ ] **Step 1: Write the failing tests**

```java
@Test void pointsDoubleEachLevel() { assertEquals(1, points(1)); assertEquals(2, points(2)); assertEquals(4, points(3)); assertEquals(16, points(5)); assertEquals(1L << 62, points(63)); }
@Test void pointsRejectsAboveCap() { assertThrows(IllegalArgumentException.class, () -> points(64)); }
@Test void saturates() { assertEquals(Long.MAX_VALUE, addSaturating(Long.MAX_VALUE - 1, 5)); }
@Test void affordable() { assertEquals(4, maxAffordableLevel(15, 5)); assertEquals(5, maxAffordableLevel(37, 5)); assertEquals(5, maxAffordableLevel(16, 5)); assertEquals(1, maxAffordableLevel(3, 1)); assertEquals(0, maxAffordableLevel(0, 5)); assertEquals(8, maxAffordableLevel(512, 8)); assertEquals(63, maxAffordableLevel(Long.MAX_VALUE, 255)); }
@Test void repairCostMatchesSpecExamples() { assertEquals(0, repairCost(1)); assertEquals(3, repairCost(4)); assertEquals(15, repairCost(16)); assertEquals(31, repairCost(21)); assertEquals(1, repairCost(2)); assertEquals(7, repairCost(5)); }
```

- [ ] **Step 2: Run `./gradlew test` — expected FAIL (class missing)**
- [ ] **Step 3: Implement `EnchantPoints`, `FriendlyLibrary` (empty `@Mod` constructor taking `IEventBus`), the Gradle files with `mod_id=friendly_enchanting_library`, `mod_group_id=dev.friendlylibrary`, `mod_version=0.1.0`, and the system property renamed to `friendlylibrary.gameTests`**
- [ ] **Step 4: Run `./gradlew clean build` — expected BUILD SUCCESSFUL, 5 tests pass**
- [ ] **Step 5: Commit** `feat(friendly-library): scaffold mod and points math`

---

### Task 2: Stock + Selection (registry-aware logic)

**Files:**
- Create: `content/LibraryStock.java`, `content/Selection.java`, `content/ModContent.java` (only the data component for now)
- Create: `src/gameTest/java/dev/friendlylibrary/tests/LibraryGameTests.java` (registration modeled on `Temporal Acceleration/src/gameTest/.../EnergyGameTests.java`, gated by `-Dfriendlylibrary.gameTests=true`) + fixture nbt

**Interfaces:**
- Consumes: `EnchantPoints.*`
- Produces:
  - `final class LibraryStock` backed by a sorted `Map<Identifier, Long>`, with zero entries dropped:
    - `static final LibraryStock EMPTY`
    - `static final Codec<LibraryStock> CODEC` (unbounded map, `Identifier` → `long`)
    - `static final StreamCodec<ByteBuf, LibraryStock> STREAM_CODEC`
    - `long points(Identifier id)`, `Map<Identifier, Long> entries()` (unmodifiable), `boolean isEmpty()`
    - `LibraryStock deposit(ItemEnchantments enchants)` — new stock, every entry credited `points(min(level, 63))`
    - `boolean canAfford(Selection selection)`, `LibraryStock debit(Selection selection)` (throws if unaffordable)
  - `ModContent.STOCK : DeferredHolder<DataComponentType<?>, DataComponentType<LibraryStock>>` (id `stock`, persistent + network codecs)
  - `final class Selection` (mutable, keeps click order, `LinkedHashMap<Holder<Enchantment>, Integer>`):
    - `boolean increment(Holder<Enchantment> e, LibraryStock stock)` — false if the next level > `maxAffordableLevel(stock.points(id), e.value().getMaxLevel())` or if `e` isn't compatible with another selected entry (`Enchantment.areCompatible`)
    - `boolean decrement(Holder<Enchantment> e)` — removes the entry at 0
    - `boolean isSelectable(Holder<Enchantment> e, LibraryStock stock)` — what the screen greys out
    - `boolean clampTo(LibraryStock stock)` — lowers/removes unpayable levels, returns whether anything changed
    - `long totalPoints()`, `boolean isEmpty()`, `Map<Holder<Enchantment>, Integer> levels()` (unmodifiable), `void clear()`
    - `ItemStack toBook()` — `EMPTY` if empty; otherwise `Items.ENCHANTED_BOOK` with `DataComponents.STORED_ENCHANTMENTS` = the selection and `DataComponents.REPAIR_COST` = `EnchantPoints.repairCost(totalPoints())`
  - Id helper: `static Identifier LibraryStock.id(Holder<Enchantment>)` via `unwrapKey()`

- [ ] **Step 1: Write the failing gametests** (enchantment holders looked up through `h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)`):
  - `deposit_decomposes` — book Sharpness III + Unbreaking II → `points(sharpness)==4`, `points(unbreaking)==2`; second deposit of Sharpness III → 8
  - `selection_respects_max_and_stock` — stock Sharpness 15: 4 increments succeed (IV), the 5th fails; stock 37: 5 succeed (V), the 6th fails (max 5); Mending stock 3: increment I ok, II fails (max 1)
  - `selection_respects_registry_compat` — Fortune selected, Silk Touch increment → false, `isSelectable(silk)==false`
  - `book_has_selection_and_repair_cost` — Sharpness V + Unbreaking III + Mending → `STORED_ENCHANTMENTS` has all three at those levels, `REPAIR_COST == 31`
  - `debit_and_clamp` — stock Sharpness 16, selection V, `debit` → 0; with stock 8 then `clampTo` → IV, returns true
  - `over_max_deposit_credits_but_caps` — deposit Sharpness X → 512 points; increments stop at V (registered max)
  - `unknown_enchantment_preserved` — decode a stock containing `othermod:ghost` = 7 via `CODEC` → `points(ghost)==7`, re-encodes identically, `deposit` of something else keeps it
- [ ] **Step 2: Run `./gradlew runGameTestServer` — expected FAIL (compilation)**
- [ ] **Step 3: Implement `LibraryStock`, `Selection`, the `STOCK` component in `ModContent` and `ModContent.register(bus)` called from `FriendlyLibrary`**
- [ ] **Step 4: Run `./gradlew clean build runGameTestServer` — expected all 7 tests pass, server exits 0**
- [ ] **Step 5: Commit** `feat(friendly-library): enchantment stock and selection rules`

---

### Task 3: Block, BlockEntity, item, assets, recipe, drop with contents

**Files:**
- Create: `content/LibraryBlock.java`, `content/LibraryBlockEntity.java`; Modify: `content/ModContent.java`
- Create: blockstate, block model (custom JSON `elements`, see below), `assets/.../items/friendly_enchanting_library.json`, textures from `tools/generate_textures.py`, recipe, loot table, `mineable/axe` tag, lang entries (block name, tooltip)
- Test: `LibraryGameTests.java`

**Interfaces:**
- Consumes: `LibraryStock`, `ModContent.STOCK`
- Produces:
  - `ModContent.LIBRARY_BLOCK`, `LIBRARY_ITEM`, `LIBRARY_ENTITY` (id `friendly_enchanting_library`), added to the `FUNCTIONAL_BLOCKS` creative tab
  - `LibraryBlockEntity`: `LibraryStock stock()`, `void setStock(LibraryStock)` (marks dirty, `version++`), `int version()`, `boolean deposit(ItemStack book)` (true + credit if `STORED_ENCHANTMENTS` is non-empty), `static boolean isDepositable(ItemStack)`; saves/loads `stock` through `ValueOutput`/`ValueInput` with `LibraryStock.CODEC`; `collectImplicitComponents` writes `STOCK`, `applyImplicitComponents` reads it (check the 26.1.2 signatures with `javap`)
  - `LibraryBlock#useWithoutItem` opens the menu (Task 5 wires the menu; until then it's a no-op)
- **Look (decided by the user):** enchanting-table shape, with a fixed mini bookshelf in place of the book. Static JSON model with two `elements`: base `[0,0,0]→[16,12,16]` (top/side/bottom textures in the style of `enchanting_table_*`, netherite palette instead of obsidian) + mini bookshelf `[5,12,5]→[11,18,11]` (sides = bookshelf texture, top/bottom = planks). Collision/selection shape = base `0..12` + mini bookshelf box `5..11 × 12..18 × 5..11`. Model `particle` = base side texture.
- Block properties: `strength(5F, 1200F)`, wood sound, `pushReaction(BLOCK)`, `noOcclusion()`, `useShapeForLightOcclusion`. Loot table: `minecraft:copy_components` from `block_entity`, including `friendly_enchanting_library:stock`, `explosion` condition removed (drops at any blast resistance).
- Item tooltip (`appendHoverText`, or a `TooltipProvider` on the component): `"%s enchantments, %s points"` / `"%s enchantements, %s points"`, only if the stock is non-empty.
- Textures: `tools/generate_textures.py` (stdlib, modeled on `Metalmorph/tools/generate_textures.py`) reads `enchanting_table_top/side/bottom.png`, `netherite_block.png`, `bookshelf.png` and `oak_planks.png` from the 26.1.2 client jar. It recolors the obsidian of the enchanting table with the `netherite_block` palette (keeping the red/diamond details) and writes `library_base_top/side/bottom.png` + `library_shelf_side.png` (the bookshelf scaled down to 6×6 px and placed in the UV) + `library_shelf_top.png`.

- [ ] **Step 1: Write the failing gametests**
  - `place_and_save` — place the block, `setStock(Sharpness 37)`, `saveWithFullMetadata` → `loadWithComponents` on a new BE → same stock
  - `drop_keeps_stock` — stock non-empty, `h.destroyBlock(pos)` (or `Block.getDrops` with a netherite axe) → a single `LIBRARY_ITEM` with `STOCK` equal; set that stack back with `setPlacedBy`/`applyComponentsFromItemStack` → stock restored
  - `shape_matches_model` — `getShape` contains the point (0.5, 0.7, 0.5) (mini bookshelf) and not (0.1, 0.9, 0.1)
  - `recipe_present` — `RecipeManager` contains `friendly_enchanting_library:friendly_enchanting_library`, and its result is `LIBRARY_ITEM`
- [ ] **Step 2: Run `./gradlew runGameTestServer` — expected FAIL**
- [ ] **Step 3: Implement the block, BE, registration, assets, recipe, loot table, tag, lang, textures script + run it**
- [ ] **Step 4: Run `./gradlew clean build runGameTestServer` — expected all tests pass**
- [ ] **Step 5: Commit** `feat(friendly-library): library block that keeps its stock`

---

### Task 4: Hopper deposit (item capability)

**Files:**
- Create: `content/DepositHandler.java`; Modify: `content/LibraryBlockEntity.java`, `content/ModContent.java` (`RegisterCapabilitiesEvent`, as in Temporal's `ModContent.register`)
- Test: `LibraryGameTests.java`

**Interfaces:**
- Consumes: `LibraryBlockEntity.isDepositable`, `stock()`, `setStock`
- Produces: `final class DepositHandler extends SnapshotJournal<LibraryStock> implements ResourceHandler<ItemResource>`: 1 slot, always empty (`getResource` → `EMPTY`, amount 0), capacity 1, `isValid` = depositable book, `insert` accepts at most 1 if depositable and credits the stock *inside the transaction* (`updateSnapshots(tx)` before mutating), `extract` → 0, `onRootCommit` → `setChanged`/`version++`. Registered for `Capabilities.Item.BLOCK` on every side.

- [ ] **Step 1: Write the failing gametests**
  - `deposit_handler_transactional` — `insert` of a Sharpness III book in a `Transaction` that is **not** committed → stock unchanged; same with `commit()` → +4; insert of a diamond or a plain book → returns 0
  - `hopper_feeds_library` — hopper above the library containing a Mending book → after `h.succeedWhen`, stock Mending == 1 and the hopper is empty
- [ ] **Step 2: Run `./gradlew runGameTestServer` — expected FAIL**
- [ ] **Step 3: Implement `DepositHandler` and register the capability**
- [ ] **Step 4: Run `./gradlew clean build runGameTestServer` — expected all tests pass**
- [ ] **Step 5: Commit** `feat(friendly-library): accept enchanted books from hoppers`

---

### Task 5: Menu + network (server side)

**Files:**
- Create: `content/LibraryMenu.java`, `network/LibraryPackets.java`; Modify: `ModContent.java` (menu type through `IMenuTypeExtension.create`, buffer = `BlockPos`), `LibraryBlock.java` (opens the menu), `FriendlyLibrary.java` (`RegisterPayloadHandlersEvent`)
- Test: `LibraryGameTests.java`

**Interfaces:**
- Consumes: `LibraryBlockEntity`, `Selection`, `LibraryStock`, `EnchantPoints`
- Produces:
  - `LibraryMenu(int id, Inventory inv, BlockPos pos)` (client) and `LibraryMenu(int id, Inventory inv, LibraryBlockEntity be)` (server). Slots in this order: `0` deposit (accepts only `isDepositable`; on `setChanged` → `be.deposit` and the slot empties), `1` output (`mayPlace` false; `mayPickup` = `!selection.isEmpty() && be.stock().canAfford(selection)`; `onTake` → `be.setStock(stock.debit(selection))`, `selection.clear()`), `2..37` player inventory. Layout copied from `FuelGeneratorMenu`; deposit at the top left, output at the bottom right of the list.
  - `boolean adjust(Identifier enchantment, boolean up)` — resolves the holder in the registry (unknown → false), `increment`/`decrement`, refreshes the output slot with `selection.toBook()`
  - `broadcastChanges()` override: if `be.version() != lastSentVersion` → `selection.clampTo(stock)`, refreshes output, sends `Sync`; also sends `Sync` after each `adjust`
  - Client side: `LibraryStock clientStock()`, `Map<Identifier, Integer> clientSelection()`, `void applySync(LibraryPackets.Sync)`
  - `LibraryPackets` (version `"1"`):
    - `record Adjust(int menuId, Identifier enchantment, boolean up)` C2S — handler: player alive, not a spectator, `containerMenu instanceof LibraryMenu m && m.containerId == menuId && m.stillValid(player)` → `m.adjust(...)`
    - `record Sync(int menuId, LibraryStock stock, Map<Identifier, Integer> selection)` S2C, `LinkedHashMap` order preserved
- `quickMoveStack`: output → player inventory through `moveItemStackTo`; the debit happens only if `onTake` is reached (stack actually moved). Inventory → deposit slot if `isDepositable`.

- [ ] **Step 1: Write the failing gametests** (FakePlayer, as in `EnergyGameTests.generatorMenu`):
  - `menu_compose_and_take` — stock Sharpness 37 + Unbreaking 6; `adjust(sharpness, up)` ×3, `adjust(unbreaking, up)` ×2 → output = book Sharpness III + Unbreaking II, repair cost 7; take via `menu.getSlot(1).onTake` + `remove` → stock 33 / 4, selection empty, output empty
  - `menu_deposit_slot` — putting a book in slot 0 credits the stock and empties the slot; a diamond is refused by `mayPlace`
  - `selection_clamps_when_stock_drops` — two menus on the same BE; menu A selects Sharpness V (stock 16); `be.setStock(...)` brings Sharpness to 8; `A.broadcastChanges()` → selection IV, output updated
  - `take_refused_when_unaffordable` — selection then stock lowered *without* `broadcastChanges` → `getSlot(1).mayPickup(player) == false`
  - `shift_take_full_inventory_no_debit` — player inventory filled with dirt; `quickMoveStack(player, 1)` → `EMPTY`, stock unchanged, book still in output
  - `adjust_unknown_id_ignored` — `adjust(othermod:ghost, true)` → false, no exception
- [ ] **Step 2: Run `./gradlew runGameTestServer` — expected FAIL**
- [ ] **Step 3: Implement `LibraryMenu`, `LibraryPackets`, and open the menu in `LibraryBlock.useWithoutItem` (`player.openMenu(provider, pos)`)**
- [ ] **Step 4: Run `./gradlew clean build runGameTestServer` — expected all tests pass**
- [ ] **Step 5: Commit** `feat(friendly-library): server-side library menu and packets`

---

### Task 6: Client screen

**Files:**
- Create: `client/FriendlyLibraryClient.java` (`@Mod(dist = Dist.CLIENT)`, `RegisterMenuScreensEvent`, `RegisterClientPayloadHandlersEvent` for `Sync` → `menu.applySync`, as in `TemporalClient`), `client/LibraryScreen.java` (`AbstractContainerScreen<LibraryMenu>`, `GuiGraphicsExtractor` API as in `FuelGeneratorScreen`), GUI texture `textures/gui/library.png` (generated by `tools/generate_textures.py` or drawn with `fill`)
- Modify: lang (`container.friendly_enchanting_library`, `"%s pts"`, tooltips for incompatible / max reached)

**Interfaces:**
- Consumes: `LibraryMenu.clientStock()`, `clientSelection()`, `LibraryPackets.Adjust`, `EnchantPoints.maxAffordableLevel`
- Produces: none (leaf)

Screen behavior (spec, "Interface"): visible lines = enchantments from `clientStock()` with points > 0 **and** present in the client registry. Sorting: non-curses by translated name, then curses (`holder.is(EnchantmentTags.CURSE)`). A line shows name, `N pts`, selected level as a Roman numeral (`Enchantment.getFullname`) or `-`. Greyed out when `!selection.isSelectable`. To evaluate this, rebuild a client-side `Selection` from `clientSelection()`, so the screen uses the same rule as the server. Left click → `Adjust(up=true)`, right click → `Adjust(up=false)`. Mouse wheel scroll when the list goes past the visible area. Tooltip: max level obtainable with the stock.

- [ ] **Step 1: `./gradlew clean build` — expected BUILD SUCCESSFUL**
- [ ] **Step 2: `./gradlew runClient`, manual QA in creative:** craft the recipe (8 bookshelves + netherite) → place → **visual: netherite enchanting table + mini bookshelf, no purple, correct icon in hand and in the inventory** → deposit Sharpness III, Unbreaking II, Fortune III, Silk Touch, Curse of Binding → the list shows 5 lines, curse last → click Sharpness ×3 → the book appears (III) → click Fortune → Silk Touch greyed out → right click lowers a level → take the book → points debited → break the block with an axe → the item shows the tooltip → place it again → stock intact
- [ ] **Step 3: Commit** `feat(friendly-library): library screen`

---

### Task 7: README + final validation

**Files:**
- Create: `Friendly Enchanting Library/README.md` (same format as `Overenchant/README.md`: recipe, points rule, max level and compatibility read from the game, anvil penalty, hoppers, keeping the stock)
- Modify: `IDEA.md` is untracked, so don't touch it.

- [ ] **Step 1: `./gradlew clean build test runGameTestServer` — expected all green**
- [ ] **Step 2: `./gradlew runServer` up to `Done`, grep the log for `ERROR|Exception` → nothing from the mod; `/give @p friendly_enchanting_library:friendly_enchanting_library` OK**
- [ ] **Step 3: Client QA from Task 6 replayed on the final jar + check for no purple texture / missing icon in the creative inventory**
- [ ] **Step 4: Commit** `docs(friendly-library): README`
