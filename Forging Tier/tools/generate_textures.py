"""Generates the mod's original 16x16 textures (stdlib only, deterministic).

Usage: python tools/generate_textures.py
"""
import random
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/forgingtier/textures/block"


def write_png(path, pixels, size=16):
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in pixels)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def compressed_cobblestone():
    rng = random.Random(1337)
    # Voronoi cells = packed pebbles, darker cracks between them, then a pressed rim.
    seeds = [(rng.uniform(0, 16), rng.uniform(0, 16), rng.randint(-14, 14)) for _ in range(11)]

    def nearest(x, y):
        dists = []
        for sx, sy, tone in seeds:
            # wrap around so the texture tiles seamlessly
            dx = min(abs(x - sx), 16 - abs(x - sx))
            dy = min(abs(y - sy), 16 - abs(y - sy))
            dists.append((dx * dx + dy * dy, tone))
        dists.sort()
        return dists[0], dists[1]

    pixels = []
    for y in range(16):
        row = []
        for x in range(16):
            (d1, tone), (d2, _) = nearest(x + 0.5, y + 0.5)
            edge = d2 ** 0.5 - d1 ** 0.5
            base = 104 + tone + rng.randint(-7, 7)
            if edge < 0.3:
                base = 58 + rng.randint(-5, 5)  # crack
            elif edge < 0.9:
                base -= 12  # pebble shading
            if x in (0, 15) or y in (0, 15):
                base = 70 + rng.randint(-4, 4)  # pressed frame
            elif x in (1, 14) or y in (1, 14):
                base = max(base, 126 + rng.randint(-4, 4))  # bevel highlight
            v = max(0, min(255, base))
            row.append((v, v, min(255, v + 3)))
        pixels.append(row)
    write_png(OUT / "compressed_cobblestone.png", pixels)


if __name__ == "__main__":
    compressed_cobblestone()
    print("textures written to", OUT)
