# Overenchant

NeoForge mod for **Minecraft 26.1.2** (NeoForge 26.1.2.126, Java 25).
New enchantments and stronger variations of vanilla ones.

## Extra Fortune (`overenchant:extra_fortune`, I–VI)

Multiplies the drops that **Fortune** already boosts (ores, crops, glowstone…), at the cost of faster wear.

| Level | Drops (needs Fortune) | Durability wear |
|---|---|---|
| I | x1.5 | x1.5 |
| II | x2 | x2 |
| III | x2.5 | x2.5 |
| IV | x3 | x3 |
| V | x3.5 | x3 |
| VI | x4 | x3 |

- **Without Fortune on the tool, there is no drop bonus**, but the wear penalty still applies.
- Applies on top of the Fortune result, before vanilla caps (`limit_count`: glowstone, melon…), so those caps still hold.
- Wear stacks with Unbreaking (Unbreaking first, then x1.5–x3). Fractions are rounded randomly, so the average is exact.
- Incompatible with Silk Touch. Goes on anything that accepts Fortune (`#minecraft:enchantable/mining_loot`).
- **Obtaining**: enchanting table (rare, weight 1; levels up to ~IV), loot chests, librarian villagers.
  Combine two books in an anvil to reach V and VI.

## Luck (`overenchant:luck`, I–V)

Armor enchantment: **+1 Luck per level** on each worn piece, via the vanilla `minecraft:attributes`
enchantment effect (no code). Pieces stack (vanilla suffixes the modifier id per slot): up to +20 with
four pieces at V. Luck improves fishing loot and any loot table that uses `quality`.

- Goes on helmet, chestplate, leggings and boots (`#minecraft:enchantable/armor`).
- **Obtaining**: enchanting table (weight 2), loot chests, librarian villagers.

## Soft Landing (`overenchant:soft_landing`, I)

Boots enchantment: **cancels all fall damage** via the vanilla `minecraft:damage_immunity` enchantment effect
(no code). Damage that bypasses invulnerability (`/kill`, void) still applies.

- Goes on boots (`#minecraft:enchantable/foot_armor`). Incompatible with Feather Falling.
- **Obtaining**: enchanting table (rare, weight 1), loot chests, librarian villagers.

## How it works

- `data/overenchant/enchantment/extra_fortune.json`: the enchantment (data-driven), plus the vanilla tags
  `in_enchanting_table`, `on_random_loot`, `tradeable`.
- `ApplyBonusCountMixin`: scales the result of Fortune's `apply_bonus` loot function.
- `EnchantmentHelperMixin`: scales `processDurabilityChange`. Not done with a vanilla `item_damage` effect because
  vanilla truncates the final value (x1.5 on 1 damage would stay 1).

## Build / run

```
./gradlew build        # jar in build/libs/, runs the unit tests
./gradlew runClient
./gradlew runServer
```
