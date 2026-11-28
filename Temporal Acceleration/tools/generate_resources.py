"""Original chrono-tech art, real cuboid item models, five tiers and recipes. Python 3, no dependencies."""
import json
import math
import os
from pathlib import Path
import struct
import zlib

SOURCE_ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ROOT = Path(os.environ.get("TEMPORAL_RESOURCE_OUTPUT", str(SOURCE_ROOT)))
TIERS = (
    ((255, 164, 80), "minecraft:copper_ingot"),
    ((85, 207, 255), "minecraft:iron_ingot"),
    ((117, 218, 133), "minecraft:gold_ingot"),
    ((203, 128, 255), "minecraft:diamond"),
    ((255, 212, 90), "minecraft:netherite_ingot"),
)
STEEL = (99, 119, 139)
DARK = (21, 31, 43)
WHITE = (220, 242, 248)
PALETTE = [DARK, STEEL, WHITE, (48, 64, 81), (178, 126, 64), (14, 22, 31)]
ASSETS = []
CLOCK_SIZE = .75
MODULE_SIZE = .75


def write_json(path, data):
    target = ROOT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def save_png(target, pixels, w, h):
    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    rows = [b"\0" + bytes(c for pixel in pixels[y*w:(y+1)*w] for c in pixel) for y in range(h)]
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                      + chunk(b"IDAT", zlib.compress(b"".join(rows))) + chunk(b"IEND", b""))


class Canvas:
    def __init__(self, color):
        self.pixels = [(*color, 255)] * (64 * 64)

    def dot(self, x, y, color):
        if 0 <= x < 64 and 0 <= y < 64:
            self.pixels[y*64+x] = (*color[:3], 255)

    def rect(self, x0, y0, x1, y1, color):
        for y in range(y0, y1):
            for x in range(x0, x1): self.dot(x, y, color)

    def line(self, x0, y0, x1, y1, color):
        n = max(abs(x1-x0), abs(y1-y0), 1)
        for i in range(n+1): self.dot(round(x0+(x1-x0)*i/n), round(y0+(y1-y0)*i/n), color)

    def ring(self, cx, cy, r0, r1, color):
        for y in range(32):
            for x in range(32):
                if r0*r0 <= (x-cx)**2+(y-cy)**2 <= r1*r1: self.dot(x, y, color)


def shade(color, factor):
    return tuple(min(255, round(c * factor)) for c in color)


def crossed_clock(canvas, cx, cy, radius, accent):
    """Ivory/brass clock with readable hands and a contrasting diagonal strike."""
    canvas.ring(cx, cy, 0, radius, (193, 146, 70))
    canvas.ring(cx, cy, 0, radius-1, (239, 238, 211))
    canvas.line(cx, cy, cx, cy-radius+3, DARK)
    canvas.line(cx, cy, cx+radius-3, cy+1, DARK)
    reach = round(radius*.65)
    for offset in (-1, 0, 1):
        canvas.line(cx-reach+offset, cy+reach, cx+reach+offset, cy-reach, DARK)
    canvas.line(cx-reach, cy+reach, cx+reach, cy-reach, accent)


def atlas(accent, kind, tier=0):
    c = Canvas(DARK)
    # Front: brushed metal bevels, a recessed dial and genuine painted circuitry.
    for y in range(32):
        for x in range(32):
            edge = min(x, y, 31-x, 31-y)
            metal = (66, 84, 103) if edge < 6 else (25, 39, 53)
            c.dot(x, y, tuple(max(0, v + ((x*7+y*3) % 3)-1) for v in metal))
    c.rect(5, 5, 27, 27, (11, 20, 30))
    c.rect(6, 6, 26, 7, shade(accent, .65))
    c.rect(6, 25, 26, 26, shade(accent, .4))
    for x, y in [(5, 5), (25, 5), (5, 25), (25, 25)]:
        c.rect(x-1, y-1, x+2, y+2, (12, 19, 28))
        c.line(x-1, y, x+1, y, (167, 187, 200))
    if kind == "matrix":
        for x in (9, 14, 19):
            for y in (9, 14, 19): c.rect(x, y, x+4, y+4, accent)
    elif kind == "range":
        c.ring(15.5, 15.5, 8, 9, accent)
        c.ring(15.5, 15.5, 4, 5, shade(accent, .6))
        c.line(7, 15, 24, 15, accent)
        c.line(15, 7, 15, 24, accent)
    elif kind == "generator":
        c.rect(8, 8, 24, 24, (14, 20, 27))
        for y in (10, 15, 20): c.rect(9, y, 23, y+2, accent)
    elif kind == "speed":
        for x in (8, 15):
            c.line(x, 9, x+7, 16, accent)
            c.line(x+7, 16, x, 23, accent)
            c.line(x+1, 9, x+8, 16, accent)
            c.line(x+8, 16, x+1, 23, accent)
    elif kind == "efficiency":
        # Battery with a minus: same framed circuit-card silhouette as the other upgrades.
        c.rect(11, 7, 20, 9, accent)
        c.rect(8, 9, 23, 24, accent)
        c.rect(10, 11, 21, 22, (12, 23, 33))
        c.rect(12, 15, 19, 18, accent)
    elif kind == "creative_speed":
        c.ring(11, 16, 3, 5, accent)
        c.ring(21, 16, 3, 5, accent)
        c.line(13, 12, 19, 20, accent)
        c.line(13, 20, 19, 12, accent)
    elif kind == "clock":
        # Rounded glass vessel: a small suspended watch, not an external badge.
        c.rect(0, 0, 32, 32, (79, 136, 158))
        c.rect(7, 12, 25, 25, (153, 206, 215))
        c.rect(9, 10, 23, 27, (169, 220, 224))
        c.rect(11, 8, 21, 13, (179, 227, 229))
        c.rect(13, 5, 19, 10, (191, 232, 230))
        # Low, calm cyan meniscus leaves space around the watch.
        c.rect(9, 23, 23, 27, (53, 161, 183))
        c.rect(10, 23, 22, 24, (117, 222, 222))
        c.rect(12, 27, 20, 28, (43, 123, 151))
        # Two broad glass highlights, no etched details.
        c.rect(7, 14, 9, 21, (233, 250, 243))
        c.rect(9, 11, 11, 14, (233, 250, 243))
        c.rect(13, 6, 14, 9, (242, 252, 242))
        c.rect(23, 17, 24, 22, (192, 237, 232))
        # Fine brass loop and simple ivory dial floating inside the bottle.
        c.rect(15, 10, 17, 13, (193, 146, 70))
        c.ring(15.5, 17, 0, 5.5, (157, 115, 53))
        c.ring(15.5, 17, 0, 4.5, (234, 196, 114))
        c.ring(15.5, 17, 0, 3.5, (239, 238, 211))
        c.line(15, 17, 15, 14, (44, 66, 75))
        c.line(15, 17, 18, 18, (44, 66, 75))
        # Narrow cork and a single brass neck collar.
        c.rect(12, 2, 20, 5, (130, 89, 51))
        c.rect(12, 2, 20, 3, (199, 155, 91))
        c.rect(13, 3, 15, 5, (164, 116, 63))
        c.rect(11, 7, 21, 9, (192, 148, 77))
        c.rect(11, 7, 21, 8, (241, 208, 132))
    elif kind == "shield":
        c.rect(0, 0, 32, 32, (48, 64, 81))
        crossed_clock(c, 16, 15, 5, accent)
    elif kind == "controller":
        c.rect(6, 6, 26, 26, (12, 23, 33))
        for y in (9, 15, 21):
            for x in (9, 15, 21):
                c.rect(x-1, y-1, x+3, y+3, (193, 146, 70))
                c.rect(x, y, x+2, y+2, accent)
    elif kind == "link":
        c.rect(8, 5, 24, 27, (18, 31, 43))
        c.ring(15.5, 15.5, 7, 9, (193, 146, 70))
        c.ring(15.5, 15.5, 0, 6, (234, 238, 216))
        c.line(15, 15, 15, 11, DARK)
        c.line(15, 15, 19, 16, DARK)
        for dx, dy in ((0, -11), (0, 11), (-11, 0), (11, 0)):
            c.rect(15+dx, 15+dy, 18+dx, 18+dy, accent)
    elif kind == "wrench":
        c.rect(12, 10, 20, 31, (38, 52, 67))
        c.rect(14, 11, 16, 29, accent)
        for y in range(16, 29, 3): c.rect(12, y, 20, y+1, (87, 106, 120))
        c.rect(8, 0, 24, 10, (161, 183, 200))
        c.rect(10, 1, 12, 8, WHITE)
        c.rect(20, 1, 22, 8, (99, 120, 141))
        c.rect(13, 10, 19, 13, (185, 135, 70))
        c.rect(14, 28, 18, 30, (9, 16, 24))
    else:
        # Literal hourglass silhouette: colored frame, pale glass, visible falling sand.
        c.rect(0, 0, 32, 32, shade(accent, .65))
        c.rect(5, 5, 27, 7, accent)
        c.rect(5, 25, 27, 27, accent)
        c.rect(6, 7, 8, 25, (73, 88, 101))
        c.rect(24, 7, 26, 25, (73, 88, 101))
        c.rect(10, 8, 22, 24, (179, 214, 220))
        c.rect(11, 8, 13, 24, (225, 242, 239))
        sand = (224, 169, 77)
        for y in range(9, 15):
            half = max(1, (15-y)//2)
            c.rect(16-half, y, 16+half, y+1, sand)
        c.rect(15, 15, 17, 20, sand)
        for y in range(20, 24):
            half = y-18
            c.rect(16-half, y, 16+half, y+1, sand)
        # Actual tier indicators are centered raised model parts below (not duplicated in the atlas).
    # Rear service panel with vents and identifying accent stripe.
    c.rect(0, 32, 32, 64, (37, 49, 63))
    c.rect(4, 36, 28, 60, (19, 29, 41))
    for y in range(40, 57, 3): c.rect(8, y, 24, y+1, (74, 90, 107))
    c.rect(4, 36, 6, 60, accent)
    if kind in ("clock", "shield"):
        # Both sides retain the same readable identity.
        for y in range(32):
            for x in range(32): c.dot(x, y+32, c.pixels[y*64+x])
    # Solid material swatches, sampled away from their boundaries by small model parts.
    for i, color in enumerate(PALETTE + [accent, shade(accent, .55)]):
        c.rect(32+i*4, 0, 36+i*4, 4, color)
    return c


def uv_swatch(index):
    return [8+index+.125, .125, 8+index+.875, .875]


def element(lo, hi, swatch=None):
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    side = uv_swatch(3 if swatch is None else swatch)
    faces = {face: {"texture": "#body", "uv": side} for face in ("north", "south", "east", "west", "up", "down")}
    if swatch is None:
        faces["south"]["uv"] = [x0/2, (16-y1)/2, x1/2, (16-y0)/2]
        faces["north"]["uv"] = [x0/2, 8+(16-y1)/2, x1/2, 8+(16-y0)/2]
    return {"from": lo, "to": hi, "faces": faces}


def model(name, canvas, elements, wrench=False):
    write_json(f"assets/temporal/items/{name}.json", {
        "model": {"type": "minecraft:model", "model": f"temporal:item/{name}"}})
    display = {
        "gui": {"rotation": [12, -22, 0], "translation": [0, 0, 0], "scale": [.95, .95, .95]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [.5, .5, .5]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "thirdperson_righthand": {"rotation": [0, -90, 0], "translation": [0, 2, 1], "scale": [.65, .65, .65]},
        "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [0, 2, 1], "scale": [.65, .65, .65]},
        "firstperson_righthand": {"rotation": [0, -25, wrench and -20 or 0], "translation": [1, 2, 1], "scale": [.8, .8, .8]},
        "firstperson_lefthand": {"rotation": [0, 25, wrench and 20 or 0], "translation": [1, 2, 1], "scale": [.8, .8, .8]},
    }
    size = CLOCK_SIZE if name in ("clock_ticker", "creative_clock_ticker") else MODULE_SIZE if name.endswith("accelerator") or name == "protection_module" else 1
    for transform in display.values():
        transform["scale"] = [round(value * size, 5) for value in transform["scale"]]
    data = {"textures": {"body": f"temporal:item/{name}", "particle": "#body"},
            "gui_light": "front", "display": display, "elements": elements}
    write_json(f"assets/temporal/models/item/{name}.json", data)
    save_png(ROOT / f"assets/temporal/textures/item/{name}.png", canvas.pixels, 64, 64)
    ASSETS.append((name, canvas, elements))


for index, (color, material) in enumerate(TIERS, 1):
    name = f"tier_{index}_accelerator"
    # Whole device, including raised tier marks, fits inside a single model pixel in depth.
    parts = [element([2, 2, 7.5], [14, 3.5, 8.4]),
             element([2, 12.5, 7.5], [14, 14, 8.4]),
             element([3, 3.5, 7.6], [4, 12.5, 8.3]),
             element([12, 3.5, 7.6], [13, 12.5, 8.3])]
    for x0, y0, x1, y1 in [(5, 10, 11, 12), (6, 9, 10, 10), (7, 7, 9, 9),
                            (6, 6, 10, 7), (5, 4, 11, 6)]:
        parts.append(element([x0, y0, 7.65], [x1, y1, 8.25]))
    for i in range(index):
        x = 8 - (index * 1.5 - .5) / 2 + i*1.5
        parts.append(element([x, 2.4, 8.4], [x+1, 2.9, 8.5], 2))
    model(name, atlas(color, "module", index), parts)
    write_json(f"data/temporal/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": ["MRM", "RCR", "MRM"],
        "key": {"M": material, "R": "minecraft:redstone" if index == 1 else f"temporal:tier_{index - 1}_accelerator",
                "C": "minecraft:clock" if index == 1 else "minecraft:redstone"},
        "result": {"id": f"temporal:{name}", "count": 1}})

# Creative modules share the validated one-pixel hourglass silhouette, without numbered tier marks.
model("creative_accelerator", atlas((232, 145, 244), "module"), parts[:-5])

# Chrono seal: brass shield with an ivory clock crossed out in cyan.
# Layered bevels stay within the validated one-pixel attachment depth.
shield = []
profile = [(3, 8, 13, 14), (3.5, 6, 12.5, 8), (4.5, 4, 11.5, 6),
           (6, 2.5, 10, 4), (7.25, 2, 8.75, 2.5)]
for x0, y0, x1, y1 in profile:
    shield.append(element([x0, y0, 7.9], [x1, y1, 8.1], 0))
    shield.append(element([x0+.15, y0, 8.1], [x1-.15, y1, 8.3], 4))
for lo, hi in [([4.2, 8, 8.3], [11.8, 12.8, 8.4]),
               ([4.7, 6.7, 8.3], [11.3, 8, 8.4]),
               ([5.7, 5, 8.3], [10.3, 6.7, 8.4]),
               ([7, 4, 8.3], [9, 5, 8.4])]:
    shield.append(element(lo, hi, 3))
# Crop to the round dial rather than a square patch, preserving the tapered shield rim.
# Dial center is lower (Y=8.5), shared by the handheld module and both orbiting shields.
for py in range(10, 21):
    half = math.isqrt(25-(py-15)**2)
    left, right = 16-half, 17+half
    top = 8.5+(15-py)/2+.25
    dial = element([8+(left-16)/2-.25, top-.5, 8.4],
                   [8+(right-16)/2-.25, top, 8.5], 3)
    dial["faces"]["south"]["uv"] = [left/4, py/4, right/4, (py+1)/4]
    shield.append(dial)
for x in (4, 11.4):
    shield.append(element([x, 12.8, 8.3], [x+.6, 13.4, 8.5], 2))
# Repeat the finished face on the reverse so both orbiting shields remain readable.
for part in list(shield):
    if part["from"][2] < 8.1: continue
    rear = {"from": [part["from"][0], part["from"][1], 16-part["to"][2]],
            "to": [part["to"][0], part["to"][1], 16-part["from"][2]],
            "faces": dict(part["faces"], north=part["faces"]["south"], south=part["faces"]["north"])}
    shield.append(rear)
model("protection_module", atlas((96, 201, 210), "shield"), shield)
write_json("data/temporal/recipe/protection_module.json", {
    "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": [" I ", "IRI", " I "],
    "key": {"I": "minecraft:iron_ingot", "R": "minecraft:redstone"},
    "result": {"id": "temporal:protection_module", "count": 1}})
write_json("data/temporal/recipe/temporal_protector.json", {
    "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": ["III", "IPI", "III"],
    "key": {"I": "minecraft:iron_ingot", "P": "temporal:protection_module"},
    "result": {"id": "temporal:temporal_protector", "count": 1}})
# Low pedestal only. Two floating shields will be rendered dynamically above it.
block = atlas((96, 201, 210), "shield")
block_parts = [element([0, 0, 0], [16, 1, 16], 3),
               element([1, 1, 1], [15, 2, 15], 1),
               element([3, 2, 3], [13, 2.5, 13], 4)]
save_png(ROOT / "assets/temporal/textures/block/temporal_protector.png", block.pixels, 64, 64)
write_json("assets/temporal/models/block/temporal_protector.json", {
    "parent": "minecraft:block/block", "textures": {"body": "temporal:block/temporal_protector", "particle": "#body"},
    "elements": block_parts})
# Preview-only motion metadata: never written into Minecraft's baked model JSON.
orbit_parts = [dict(part, preview_orbit=offset) for offset in (0, 180) for part in shield]
ASSETS.append(("temporal_protector", block, block_parts + orbit_parts))
write_json("assets/temporal/blockstates/temporal_protector.json", {
    "variants": {"": {"model": "temporal:block/temporal_protector"}}})
# Item form shows the same two shields frozen at a readable angle; placed form animates client-side.
item_parts = list(block_parts)
for sign in (1, -1):
    for part in shield:
        corners = [(8+sign*.8*(x-8), 9+.8*(y-8), 8+sign*(4.3+.8*(z-8)))
                   for x in (part["from"][0], part["to"][0])
                   for y in (part["from"][1], part["to"][1])
                   for z in (part["from"][2], part["to"][2])]
        faces = dict(part["faces"])
        if sign == -1:
            faces.update(north=part["faces"]["south"], south=part["faces"]["north"],
                         east=part["faces"]["west"], west=part["faces"]["east"])
        item_parts.append({"from": [min(c[i] for c in corners) for i in range(3)],
                           "to": [max(c[i] for c in corners) for i in range(3)], "faces": faces,
                           "rotation": {"origin": [8, 9, 8], "axis": "y", "angle": 45, "rescale": False}})
write_json("assets/temporal/models/item/temporal_protector.json", {
    "parent": "minecraft:block/block", "textures": {"body": "temporal:block/temporal_protector", "particle": "#body"},
    "elements": item_parts})
write_json("assets/temporal/items/temporal_protector.json", {
    "model": {"type": "minecraft:model", "model": "temporal:item/temporal_protector"}})
write_json("data/temporal/loot_table/blocks/temporal_protector.json", {
    "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": "temporal:temporal_protector"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tag in ("mineable/pickaxe", "needs_stone_tool"):
    write_json(f"data/minecraft/tags/block/{tag}.json", {"replace": False, "values": ["temporal:temporal_protector"]})

clock = [element([x0, y0, 7.2], [x1, y1, 8.8]) for x0, y0, x1, y1 in
         [(6, 2, 10, 2.5), (4.5, 2.5, 11.5, 3.5), (3.5, 3.5, 12.5, 5),
          (3, 5, 13, 8.5), (3.5, 8.5, 12.5, 10), (4.5, 10, 11.5, 11),
          (6, 11, 10, 13.5), (6, 13.5, 10, 15)]]
# Collar hugs the neck; the dial stays flush behind the glass silhouette.
clock += [element([5.5, 11.5, 7], [10.5, 12.5, 9])]
model("clock_ticker", atlas((85, 226, 232), "clock"), clock)
model("creative_clock_ticker", atlas((232, 145, 244), "clock"), clock)

wrench = [element([7, 1, 7], [9, 10, 9]), element([6, 9, 7], [10, 12, 9]),
          element([4, 11, 7], [12, 13, 9]), element([4, 13, 7], [6, 16, 9]),
          element([10, 13, 7], [12, 16, 9])]
for y in (2, 4, 6, 8): wrench.append(element([6.6, y, 6.7], [9.4, y+.7, 9.3], 3))
wrench += [element([7.6, 2, 9.3], [8.4, 8.7, 9.5], 6)]
model("wrench", atlas((85, 207, 255), "wrench"), wrench, True)

# Compact nine-port control cabinet and a hand-held coordinate seal, in the same brass/cyan DA.
controller_canvas = atlas((85, 221, 224), "controller")
controller_parts = [element([0, 0, 0], [16, 1, 16], 3),
                    element([1, 1, 1], [15, 15, 15]),
                    element([0, 15, 0], [16, 16, 16], 1),
                    element([1, 2, .8], [15, 2.5, 15.2], 4),
                    element([1, 13.5, .8], [15, 14, 15.2], 4)]
for x in (1, 14):
    for y in (3, 12): controller_parts.append(element([x, y, 15], [x+.6, y+.6, 15.3], 2))
model("temporal_controller", controller_canvas, controller_parts)
save_png(ROOT / "assets/temporal/textures/block/temporal_controller.png", controller_canvas.pixels, 64, 64)
write_json("assets/temporal/models/block/temporal_controller.json", {
    "parent": "minecraft:block/block", "textures": {"body": "temporal:block/temporal_controller", "particle": "#body"},
    "elements": controller_parts})
write_json("assets/temporal/blockstates/temporal_controller.json", {
    "variants": {f"facing={face}": {"model": "temporal:block/temporal_controller", "y": yaw}
                 for face, yaw in (("north", 180), ("east", 270), ("south", 0), ("west", 90))}})
write_json("data/temporal/loot_table/blocks/temporal_controller.json", {
    "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": "temporal:temporal_controller"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tag in ("mineable/pickaxe", "needs_stone_tool"):
    write_json(f"data/minecraft/tags/block/{tag}.json", {
        "replace": False, "values": ["temporal:temporal_protector", "temporal:temporal_controller", "temporal:fuel_generator"]})
write_json("data/c/tags/item/tools/wrench.json", {"replace": False, "values": ["temporal:wrench"]})
generator_canvas = atlas((231, 151, 76), "generator")
generator_parts = [element([0, 0, 0], [16, 16, 16])]
for y in (3, 6, 9): generator_parts.append(element([3, y, 15.9], [13, y+1, 16], 6))
for x in (1, 14): generator_parts.append(element([x, 2, 15.9], [x+1, 14, 16], 4))
generator_parts += [element([3, 13, 15.9], [13, 14, 16], 3), element([3, 1, 15.9], [13, 2, 16], 3)]
model("fuel_generator", generator_canvas, generator_parts)
save_png(ROOT / "assets/temporal/textures/block/fuel_generator.png", generator_canvas.pixels, 64, 64)
write_json("assets/temporal/models/block/fuel_generator.json", {
    "parent": "minecraft:block/block", "textures": {"body": "temporal:block/fuel_generator", "particle": "#body"}, "elements": generator_parts})
write_json("assets/temporal/blockstates/fuel_generator.json", {
    "variants": {f"facing={face}": {"model": "temporal:block/fuel_generator", "y": yaw}
                 for face, yaw in (("north", 180), ("east", 270), ("south", 0), ("west", 90))}})
write_json("data/temporal/loot_table/blocks/fuel_generator.json", {
    "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "temporal:fuel_generator"}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
write_json("data/temporal/recipe/fuel_generator.json", {
    "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": ["III", "IFI", "IRI"],
    "key": {"I": "minecraft:iron_ingot", "F": "minecraft:furnace", "R": "minecraft:redstone"},
    "result": {"id": "temporal:fuel_generator", "count": 1}})
link_parts = [element([4, 3, 7.3], [12, 13, 8.3])]
for x in (3, 12): link_parts.append(element([x, 4, 7], [x+1, 12, 8.5], 4))
for y in (2, 13): link_parts.append(element([4, y, 7], [12, y+1, 8.5], 4))
for x in (4, 11):
    for y in (3, 12): link_parts.append(element([x, y, 8.3], [x+.6, y+.6, 8.6], 2))
model("target_link", atlas((85, 221, 224), "link"), link_parts)
advanced_parts = list(link_parts)
for x in (3, 11):
    for y in (2, 12):
        advanced_parts.append(element([x, y, 8.5], [x+2, y+2, 8.9], 6))
model("advanced_target_link", atlas((235, 242, 250), "link"), advanced_parts)
write_json("data/temporal/recipe/advanced_target_link.json", {
    "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": [" G ", "GLG", " G "],
    "key": {"G": "minecraft:gold_ingot", "L": "temporal:target_link"},
    "result": {"id": "temporal:advanced_target_link", "count": 1}})
for name, pattern, key in (
        ("temporal_controller", ["IRI", "ACA", "III"], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "A": "temporal:tier_3_accelerator", "C": "minecraft:clock"}),
        ("target_link", [" I ", "RCR", " I "], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "C": "minecraft:compass"})):
    write_json(f"data/temporal/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern, "key": key,
        "result": {"id": f"temporal:{name}", "count": 1}})

for name, kind, accent, center in (
        ("expansion_matrix", "matrix", (85, 221, 224), "minecraft:chest"),
        ("range_extender", "range", (231, 187, 97), "minecraft:ender_pearl"),
        ("speed_booster", "speed", (99, 237, 167), "temporal:tier_1_accelerator"),
        ("efficiency_upgrade", "efficiency", (125, 180, 255), "minecraft:quartz"),
        ("creative_speed_booster", "creative_speed", (232, 145, 244), None)):
    parts = [element([3, 3, 7], [13, 13, 8])]
    for x in (2, 13): parts.append(element([x, 4, 7], [x+1, 12, 8.5], 4))
    for y in (2, 13): parts.append(element([4, y, 7], [12, y+1, 8.5], 4))
    model(name, atlas(accent, kind), parts)
    if center is None: continue  # Creative upgrade, intentionally no survival recipe.
    write_json(f"data/temporal/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": [" G ", "RCR", " I "],
        "key": {"G": "minecraft:gold_ingot", "R": "minecraft:redstone", "C": center, "I": "minecraft:iron_ingot"},
        "result": {"id": f"temporal:{name}", "count": 1}})

for language in ("fr_fr", "en_us"):
    path = f"assets/temporal/lang/{language}.json"
    data = json.loads((SOURCE_ROOT / path).read_text(encoding="utf-8"))
    data.pop("item.temporal.time_reservoir", None)
    data["item.temporal.clock_ticker"] = "Clock Ticker"
    french = language == "fr_fr"
    data["item.temporal.creative_clock_ticker"] = "Clock Ticker créative" if french else "Creative Clock Ticker"
    data["item.temporal.creative_accelerator"] = "Module temporel créatif" if french else "Creative Temporal Module"
    data["tooltip.temporal.unlimited_time"] = "Temps illimité" if french else "Unlimited time"
    data["tooltip.temporal.disabled"] = "Désactivé" if french else "Disabled"
    data["item.temporal.protection_module"] = "Module anti-accélération" if french else "Acceleration Shield Module"
    data["block.temporal.temporal_protector"] = "Protecteur temporel" if french else "Temporal Protector"
    data["message.temporal.protected"] = "Ce bloc est protégé contre l’accélération." if french else "This block is protected against acceleration."
    data["message.temporal.protection_remove"] = "Accroupissement + clic droit à la clé pour retirer la protection." if french else "Sneak + right-click with the wrench to remove this shield."
    additions = {
        "tooltip.temporal.wrench_rotate": ("Clic droit : tourner le contrôleur ou le générateur.", "Right-click: rotate a controller or generator."),
        "tooltip.temporal.wrench_dismantle": ("Accroupi + clic droit : démonter, inventaire restitué.", "Sneak + right-click: dismantle, recovering the inventory."),
        "tooltip.temporal.wrench_modules": ("Module posé : réglages / retrait prioritaires.", "Attached module: settings / removal take priority."),
        "tooltip.temporal.wrench_energy": ("Le RF et la combustion ne sont pas conservés au démontage.", "Stored RF and burn progress are not retained when dismantled."),
        "block.temporal.temporal_controller": ("Contrôleur temporel", "Temporal Controller"),
        "block.temporal.fuel_generator": ("Générateur à combustible", "Fuel Generator"),
        "screen.temporal.rf_required": ("Besoin : %s RF/t", "Required: %s RF/t"),
        "screen.temporal.power_0": ("En veille", "Idle"),
        "screen.temporal.power_1": ("Alimenté", "Powered"),
        "screen.temporal.power_2": ("Énergie insuffisante", "Insufficient energy"),
        "screen.temporal.burn_remaining": ("Combustion restante : %s ticks", "Burn remaining: %s ticks"),
        "screen.temporal.generator_burn": ("Combustion · %s %%", "Burn · %s %%"),
        "screen.temporal.generator_idle": ("En veille", "Idle"),
        "screen.temporal.generator_paused": ("Réserve pleine · pause", "Buffer full · paused"),
        "screen.temporal.generator_producing": ("En production", "Generating"),
        "item.temporal.expansion_matrix": ("Expansion Matrix", "Expansion Matrix"),
        "item.temporal.range_extender": ("Range Extender", "Range Extender"),
        "item.temporal.speed_booster": ("Speed Booster", "Speed Booster"),
        "item.temporal.efficiency_upgrade": ("Module d’efficacité", "Efficiency Upgrade"),
        "tooltip.temporal.efficiency": ("−5 % de consommation par item (max. 5 : −25 % au total).", "−5% energy consumption per item (max. 5: −25% total)."),
        "item.temporal.creative_speed_booster": ("Creative Speed Booster", "Creative Speed Booster"),
        "screen.temporal.controller_upgrades": ("Upgrades", "Upgrades"),
        "screen.temporal.show_upgrades": ("Afficher les upgrades", "Show upgrades"),
        "screen.temporal.hide_upgrades": ("Masquer les upgrades", "Hide upgrades"),
        "screen.temporal.controller_status_6": ("Emplacement verrouillé : ajoutez une Expansion Matrix.", "Locked slot: install an Expansion Matrix."),
        "item.temporal.target_link": ("Sceau de liaison", "Target Link"),
        "item.temporal.advanced_target_link": ("Advanced Target Link", "Advanced Target Link"),
        "message.temporal.area_start": ("Point A : %s, %s, %s · choisissez B (18 blocs maximum, extrémités incluses).", "Point A: %s, %s, %s · select B (18 blocks maximum, endpoints included)."),
        "message.temporal.area_bound": ("Zone enregistrée : %s blocs. Prochain clic : nouvelle sélection.", "Area recorded: %s blocks. Next click starts a new selection."),
        "message.temporal.area_oversized": ("Zone trop grande : %s blocs, maximum 18. Choisissez un autre point B.", "Area too large: %s blocks, maximum 18. Choose another point B."),
        "tooltip.temporal.area_unbound": ("Clic droit sur A, puis B : zone de 18 blocs maximum.", "Right-click A, then B: area of at most 18 blocks."),
        "tooltip.temporal.area_linked": ("Zone enregistrée · un seul sceau par emplacement", "Area recorded · one link per slot"),
        "message.temporal.invalid_target": ("Cible incompatible, désactivée ou protégée.", "Target incompatible, disabled or protected."),
        "message.temporal.target_bound": ("Liaison enregistrée : %s, %s, %s", "Target recorded: %s, %s, %s"),
        "tooltip.temporal.unbound": ("Clic droit sur une machine ou une culture pour la lier.", "Right-click a machine or crop to bind it."),
        "tooltip.temporal.linked": ("Cible enregistrée · un seul sceau par emplacement", "Target recorded · one link per slot"),
        "screen.temporal.controller_slot": ("Emplacement %s", "Slot %s"),
        "screen.temporal.controller_slot_hint": ("Configurer : clic droit / Maj + clic gauche", "Edit slot: Right-click / Shift + left-click"),
        "screen.temporal.controller_identify_hint": ("Voir/masquer la cible : Ctrl + clic droit", "Show/hide target: Ctrl + right-click"),
        "screen.temporal.controller_scroll_hint": ("Changer d’emplacement : Ctrl + molette", "Previous/next slot: Ctrl + scroll"),
        "screen.temporal.controller_zoned": ("Zone liée", "Zoned"),
        "screen.temporal.controller_linked": ("Bloc lié", "Linked"),
        "screen.temporal.controller_status_0": ("Insérez un sceau de liaison.", "Insert a bound target link."),
        "screen.temporal.controller_status_1": ("Liaison active", "Link ready"),
        "screen.temporal.controller_status_2": ("Cible hors zone ou autre dimension.", "Target outside cube or in another dimension."),
        "screen.temporal.controller_status_3": ("Cible déchargée ou liaison invalidée.", "Target unloaded or link invalidated."),
        "screen.temporal.controller_status_4": ("Cible désactivée, protégée ou blacklistée.", "Target disabled, protected or blacklisted."),
        "screen.temporal.controller_status_5": ("Doublon : utilisez un seul slot par cible.", "Duplicate: use one slot per target."),
    }
    data.update({key: values[0 if french else 1] for key, values in additions.items()})
    data["screen.temporal.creative_module"] = "Module créatif" if french else "Creative Module"
    data["screen.temporal.close"] = "Fermer" if language == "fr_fr" else "Close"
    data.pop("screen.temporal.radius", None)
    data["screen.temporal.horizontal_radius"] = "Horizontal (X/Z)" if french else "Horizontal (X/Z)"
    data["screen.temporal.vertical_radius"] = "Vertical (Y)" if french else "Vertical (Y)"
    for index in range(1, 6):
        data[f"item.temporal.tier_{index}_accelerator"] = (f"Module temporel — Tier {index}"
            if language == "fr_fr" else f"Temporal Module — Tier {index}")
    write_json(path, data)

# Approved pixel art and static beveled emitter replace the historical prototypes above.
from approved_art import apply as apply_approved_art
apply_approved_art(ROOT, write_json, save_png)
print("Generated approved flat modules, links/upgrades, cube machines and static protector; recipes/translations preserved.")
