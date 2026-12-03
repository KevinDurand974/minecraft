# Friendly Enchanting Library

NeoForge mod for **Minecraft 26.1.2** (NeoForge 26.1.2.126, Java 25).
A library block that stores enchanted books as points, then lets you compose a custom enchanted book for free.

## Recipe and look

**8 bookshelves around 1 netherite ingot.** The block looks like a netherite-coloured enchanting table
with a mini bookshelf floating above it: like the enchanting table book, it bobs and turns towards
the nearest player within 3 blocks, and spins slowly when nobody is around.

## Depositing books

Put enchanted books in the library, either through the UI slot or with **hoppers / pipes** (insert only).
Each enchantment level N adds **2^(N-1) points**:

| Level | Points |
|---|---|
| I | 1 |
| II | 2 |
| III | 4 |
| IV | 8 |
| V | 16 |

## Composing a book

- **Left click** on an enchantment adds it to the output book or raises its level; **right click** lowers it.
- The **search box** above the list filters by name (case and accents ignored) or by id; right click it to clear.
- Max level and compatibility are read from the game's own data, so it works with any mod or datapack enchantment.
- It is **free**: no XP and no blank book needed. The points are debited when you take the book.

## Anvil penalty

The output book carries an anvil penalty from the total points P it cost:
repair cost = `2^ceil(log2 P) - 1` (e.g. Sharpness V = 16 points, so a repair cost of 15).

| Total points P | Repair cost |
|---|---|
| 1 | 0 |
| 2 | 1 |
| 3-4 | 3 |
| 5-8 | 7 |
| 9-16 | 15 |
| 17-32 | 31 |

## Keeping the stock

- Breaking the library keeps its stock inside the item. The tooltip shows the number of enchantments and the total points.
- Blast resistance is 1200 (same as obsidian-class blocks).
- Curses are stored too.
- Enchantments from mods that were later removed are kept in the stock but hidden; they reappear if their mod returns.
- Lines that are incompatible with the current selection are greyed out.
- The library is immune to the Ender Dragon and the Wither, and the item is fireproof.
- Breaking it in creative mode still drops the item with its stock.

## Build / run

```
./gradlew build                # jar in build/libs/, runs the unit tests
./gradlew runGameTestServer    # in-world game tests
./gradlew runClient
./gradlew runServer
```
