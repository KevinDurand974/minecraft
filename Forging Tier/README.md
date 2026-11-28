# Forging Tier

NeoForge mod for **Minecraft 26.1.2** (NeoForge 26.1.2.126, Java 25).
It upgrades a tool or weapon to a higher material tier **directly in an anvil**:

| Left slot (anvil) | Right slot | Result |
|---|---|---|
| Wooden pickaxe | Compressed Cobblestone | Stone pickaxe |
| Iron pickaxe | Diamond block | Diamond pickaxe |
| Iron pickaxe | Netherite block | Netherite pickaxe |
| Stone sword | Copper block | Copper sword |

- **The block determines the target tier**: any tool from a *lower* tier + one block of the target tier gives that tier's tool (you can skip tiers).
- The tool type is kept: pickaxe → pickaxe, sword → sword (pickaxe, axe, shovel, hoe, sword, spear by default).
- **Everything is kept**: enchantments, name, trims, custom data… Wear carries over **proportionally** (a half-worn iron pickaxe becomes a half-worn diamond pickaxe).
- The renaming field works as in vanilla. One block is consumed.

## Default tiers

| Tier | Rank | Material (right slot) | Levels |
|---|---|---|---|
| Wood | 0 | — (starting tier only) | — |
| Gold | 50 | `#c:storage_blocks/gold` | 2 |
| Stone | 100 | `#c:storage_blocks/cobblestone` (Compressed Cobblestone) | 2 |
| Copper | 200 | `#c:storage_blocks/copper` | 3 |
| Iron | 300 | `#c:storage_blocks/iron` | 5 |
| Diamond | 400 | `#c:storage_blocks/diamond` | 10 |
| Netherite | 500 | `#c:storage_blocks/netherite` | 15 |

**Compressed Cobblestone**: 9 cobblestone ⇄ 1 block, tagged `c:storage_blocks/cobblestone`.
If another mod already registers a block with exactly the id `<ns>:compressed_cobblestone`, Forging Tier
**does not register its own** (nor its recipes, loot table or tag entries) and uses the other mod's block
instead. The stone tier accepts any `*:compressed_cobblestone` (as well as `#c:storage_blocks/cobblestone`).

In `material`, the `*:<path>` syntax accepts an item with exactly that path from any mod.

## Compatibility with other mods

Three layers, from most to least precise:

1. **Pre-made tier files** for common materials (bronze, steel, osmium, emerald, silver, electrum, invar, rose gold, lapis, refined glowstone/obsidian, enderite). They stay inactive until a mod provides `<ns>:<material>_pickaxe` etc. The material is `#c:storage_blocks/<material>` by default.
2. **Auto-detection** (config `discoverUnknownMaterials`, on by default): any set of `<ns>:<material>_<type>` items that has no tier file is detected if the tag `c:storage_blocks/<material>` is non-empty. Its rank is estimated from durability, placed between the known tiers.
3. **Datapack**: add or replace a file in `data/<ns>/forgingtier/tier/<name>.json`.

```json
{
  "rank": 350,
  "material": ["#c:storage_blocks/steel", "othermod:hardened_steel_block"],
  "xp_cost": 7,
  "auto": "steel",
  "tools": { "paxel": "mekanismtools:steel_paxel" }
}
```

- `rank` (required): higher means better. Upgrades only go up.
- `material`: item id or `#tag`, or a list of them. Missing and without `auto` → this tier can only be a starting point.
- `xp_cost`: levels (1..39). Default ≈ rank / 40.
- `auto`: picks up `*:<auto>_<type>` for every configured tool type.
- `tools`: explicit tools (id or list of ids). Unknown ids are ignored.

To disable a built-in tier, override its file (same path, e.g. `data/forgingtier/forgingtier/tier/gold.json`) with `"rank"` and no `tools`/`auto`.

> Tiers are a *datapack registry*: they are synced to clients (and to JEI) but are read when the world loads, not on `/reload`. Changes to tags and config, however, apply right away.

## Config (`world/serverconfig/forgingtier-server.toml`)

- `enabled`: master switch.
- `discoverUnknownMaterials`: auto-detection of unknown materials.
- `toolTypes`: suffixes recognized (`pickaxe, axe, shovel, hoe, sword, spear`). Add `paxel`, `hammer`, `excavator`… for mods that have them.
- `excludedItems`: items that can never be upgraded nor produced.
- `xpCostMultiplier`: multiplier on the level cost.

## JEI (optional)

When JEI is installed, a **Forging Tier** tab (catalysts: anvils) lists every possible upgrade **based on the mods and tags actually present**: lower-tier tools of the same type + material → result, with the level cost.

## Development

```
./gradlew build          # compile + unit tests
./gradlew runClient      # client with JEI
./gradlew runServer      # dedicated server (logs the resolved tiers on startup)
./gradlew runCompatServer  # same + a fake mod that already provides compressed_cobblestone
python tools/generate_textures.py   # regenerate the original textures
```
