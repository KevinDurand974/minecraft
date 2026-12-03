"""Generates the Crack Stick assets and data files (deterministic, Pillow).

  textures/item/crack_stick.png    diagonal glow stick sprite
  textures/block/crack_stick.png   strip used by the lying-stick block model
  items/, models/item/, models/block/, blockstates/   (assets)
  loot_table/blocks/, recipe/                         (data)
  lang/en_us.json, lang/fr_fr.json

Usage: python tools/generate_assets.py
"""
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
NS = "crack_stick"
ID = "crack_stick"
RID = f"{NS}:{ID}"
ASSETS = ROOT / "src/main/resources/assets" / NS
DATA = ROOT / "src/main/resources/data" / NS

CAP_DARK = (70, 70, 76, 255)
CAP_LIGHT = (120, 120, 128, 255)
EDGE = (200, 214, 214, 255)
BODY = (232, 246, 244, 255)
CORE = (255, 255, 255, 255)


def item_texture():
    """A 2-pixel-wide stick on the diagonal from bottom-left to top-right, grey caps at both ends."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    length = 11  # steps along the diagonal, from (2, 13) to (12, 3)
    for i in range(length):
        x, y = 2 + i, 13 - i
        cap = i < 2 or i >= length - 2
        px[x, y] = CAP_LIGHT if cap else CORE
        px[x + 1, y] = CAP_DARK if cap else BODY
        px[x + 1, y + 1] = CAP_DARK if cap else EDGE
    return img


def block_texture():
    """Strip at columns 7-8: rows 0-1 = end cap (for the model's end faces), rows 2-13 = stick body."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(0, 2):
        px[7, y] = CAP_LIGHT
        px[8, y] = CAP_DARK
    for y in range(2, 14):
        cap = y in (2, 3, 12, 13)
        px[7, y] = CAP_LIGHT if cap else CORE
        px[8, y] = CAP_DARK if cap else BODY
    return img


def block_model(tex):
    """A 2x2x12 stick lying on the floor along Z. Fully emissive faces so it glows."""
    side = {"uv": [7, 2, 9, 14], "texture": "#stick"}
    end = {"uv": [7, 0, 9, 2], "texture": "#stick"}
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {"stick": tex, "particle": tex},
        "elements": [{
            "from": [7, 0, 2],
            "to": [9, 2, 14],
            "light_emission": 15,
            "shade": False,
            "faces": {
                "up": dict(side),
                "down": dict(side),
                "east": dict(side, rotation=90),
                "west": dict(side, rotation=90),
                "north": dict(end),
                "south": dict(end),
            },
        }],
    }


def variants(model):
    """Rotations of the floor model for each facing (same scheme as vanilla amethyst clusters).
    On the floor and ceiling the axis turns the stick a quarter; on walls the stick stands vertically."""
    wall_y = {"north": 0, "east": 90, "south": 180, "west": 270}
    out = {}
    for facing in ("down", "up", "north", "south", "west", "east"):
        for axis in ("x", "z"):
            v = {"model": model}
            if facing == "up":
                if axis == "x":
                    v["y"] = 90
            elif facing == "down":
                v["x"] = 180
                if axis == "x":
                    v["y"] = 90
            else:
                v["x"] = 90
                if wall_y[facing]:
                    v["y"] = wall_y[facing]
            out[f"axis={axis},facing={facing}"] = v
    return out


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main():
    for kind, image in (("item", item_texture()), ("block", block_texture())):
        out = ASSETS / "textures" / kind / f"{ID}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        image.save(out)

    write_json(ASSETS / "items" / f"{ID}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{ID}"}})
    write_json(ASSETS / "models/item" / f"{ID}.json",
               {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{ID}"}})
    write_json(ASSETS / "models/block" / f"{ID}.json", block_model(f"{NS}:block/{ID}"))
    write_json(ASSETS / "blockstates" / f"{ID}.json", {"variants": variants(f"{NS}:block/{ID}")})

    write_json(DATA / "loot_table/blocks" / f"{ID}.json", {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": RID}],
            "rolls": 1.0,
        }],
        "random_sequence": f"{NS}:blocks/{ID}",
    })
    write_json(DATA / "recipe" / f"{ID}.json", {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:stick", "minecraft:glowstone_dust"],
        "result": {"id": RID, "count": 4},
    })

    write_json(ASSETS / "lang/en_us.json", {f"block.{NS}.{ID}": "Crack Stick", f"entity.{NS}.{ID}": "Crack Stick"})
    write_json(ASSETS / "lang/fr_fr.json", {f"block.{NS}.{ID}": "Crack Stick", f"entity.{NS}.{ID}": "Crack Stick"})


if __name__ == "__main__":
    main()
