# Forging Tier

**Upgrade your tools, weapons and armor to a better material right in the anvil — without losing a single enchantment.**

Found the perfect iron pickaxe with Fortune III and Efficiency IV? Don't throw it away when you find diamonds.
Put it in an anvil with a **block of diamond** and get a diamond pickaxe back, with everything it had.

| Left slot | Right slot | Result |
|---|---|---|
| Wooden Pickaxe | Compressed Cobblestone | Stone Pickaxe |
| Iron Pickaxe | Block of Diamond | Diamond Pickaxe |
| Iron Sword | Block of Netherite | Netherite Sword |
| Stone Axe | Block of Copper | Copper Axe |
| Leather Chestplate | Block of Iron | Iron Chestplate |

## How it works

- **The block decides the tier.** Any tool from a lower tier + one storage block of the target tier gives that
  tier's tool. Tiers can be skipped: iron straight to netherite works.
- **Everything is kept**: enchantments, custom name, trims, and any other data on the item.
- **Durability carries over proportionally**: a half-worn iron pickaxe becomes a half-worn diamond pickaxe.
- **Fixed cost: 5 levels** and one block, whatever the tier. You can rename the item at the same time, as usual.
- The tool type never changes: a pickaxe stays a pickaxe, a katana stays a katana.

## Works with your modpack

Forging Tier is built to work with as many mods as possible:

- **Armor too**: helmets, chestplates, leggings and boots, from leather and chainmail up.
- **Around 45 tool and weapon types**: pickaxes, axes, shovels, hoes, swords, spears, paxels, hammers, excavators,
  sickles, scythes, knives, daggers, katanas, greatswords, battleaxes, halberds, rapiers, longbows and more.
- **70+ ready-made tiers** that switch on only when the matching mod is installed: common metals and alloys
  (tin, bronze, steel, silver, electrum, invar, titanium, platinum, ruby, sapphire, mythril…),
  **Just Dire Things** (ferricore → blazegold → celestigem → eclipse alloy, paxels included),
  **Mekanism Tools**, **Botania**, **Twilight Forest**, **The Aether**, **Undergarden**, **BetterEnd**,
  **Cyclic**, **AllTheModium** and others.
- **Automatic detection**: tool and armor sets from unknown mods are picked up when their material has a storage
  block, and ranked by their real stats (mining level, attack, speed, armor, durability). Energy-powered gear always
  ranks above gear that wears out.
- When several mods add the same tool, the upgrade gives you the one **from the same mod** as your tool.

## New blocks

| Block | Recipe | Used for |
|---|---|---|
| Compressed Cobblestone | 9 Cobblestone | Stone tier |
| Compressed Sandstone | 9 Sandstone | Sandstone tier (only when a mod adds sandstone tools) |
| Block of Crystallized Obsidian | 8 Crystallized Obsidian around a Block of Diamond | Crystallized Obsidian tier (Cyclic only) |

If another mod already adds a block with the same name (Cyclic's Compressed Cobblestone, for example),
Forging Tier uses that one instead of adding a duplicate.

## JEI

With **JEI** installed (optional), three tabs — **Tools**, **Weapons** and **Armor** — show every upgrade available in your
pack. Press **R** on a tool to see how to get it, or **U** on a tool or a block to see what it can become.

## For pack makers

- **Datapacks** can add or change tiers (`data/<namespace>/forgingtier/tier/*.json`): rank, material blocks or
  tags, and tool lists.
- **Server config**: level cost, tool and weapon types, excluded items, automatic detection on/off.
  Synced to clients, so JEI always shows what the server allows.
- **Full tier list** (`config/forgingtier-tiers.toml`): every tier and item found in your pack, generated
  automatically. Turn tiers or single items on and off, change the tier order, the upgrade blocks and costs, move an
  item to another tier, or create your own tiers. Edits are kept when the file is regenerated, and apply with `/reload`.

---

Requires **NeoForge** for Minecraft **26.1.2**. JEI is optional. Server and client.
