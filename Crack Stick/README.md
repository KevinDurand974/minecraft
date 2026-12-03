# Crack Stick

NeoForge mod for **Minecraft 26.1.2** (NeoForge 26.1.2.126, Java 25).
A throwable white glow stick that lights its surroundings at all times.

## Recipe

Shapeless: **1 stick + 1 glowstone dust → 4 crack sticks**.

## Placing and throwing

- **Right click on a block within reach**: the stick is stuck directly on the clicked face (floor, wall or ceiling).
- **Right click anywhere else**, stick in the **main hand**: hold to charge. The hand winds up over the shoulder
  in first person and the arm is raised in third person. Full charge takes 1 second. **Release** to throw.
  A quick tap (under 3 ticks) throws nothing.
- The stick falls under gravity and **sticks to the first face it hits**, lying flat against it:
  on the floor, against a wall (standing vertically) or under the ceiling. It never floats in the air.
- A face that cannot hold it (a fence side, lava, an occupied spot) or a mob makes it bounce. After 6 bounces it drops as an item.
- It can stick underwater: the block is then waterlogged.
- If its supporting block is removed, the stick drops. Break it (instantly) to get it back.
- A fully charged throw goes about two thirds as far as a snowball.

## Light

- Light level **12** (a torch is 14). It is still well lit 5 blocks away (level 7) and fades out at 12.
- The placed stick emits real light.
- Sticks **held** (either hand, by any player or mob), **dropped** on the ground or **flying** give a client-side
  **dynamic light**. It is computed by distance and redrawn as the source moves. It does not stop mobs from spawning,
  and it can shine through thin walls.

## Build / run

```
python tools/generate_assets.py  # regenerates the textures, models, recipe, loot table and lang
./gradlew build                  # jar in build/libs/, runs the unit tests
./gradlew runClient
./gradlew runServer
```
