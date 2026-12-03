"""Builds the Friendly Enchanting Library block textures (stdlib only, deterministic).

  library_base_top/side/bottom   enchanting_table_* with the obsidian recoloured with the netherite_block palette
                                 (red cloth and diamond details are kept untouched)
  library_shelf_side             32x32 original drawing: oak frame, two shelves of books, one "enchanted" spine
                                 per shelf at most (the floating shelf model maps each face with uv [0,0,16,16])
  library_shelf_top              32x32 original drawing: staggered oak planks with a dark frame

Usage: python tools/generate_textures.py <minecraft client or merged jar>
  e.g. build/moddev/artifacts/minecraft-patched-26.1.2.126-merged.jar
"""
import random
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/friendly_enchanting_library/textures/block"

OBSIDIAN_MAX = 90      # brightest channel of an obsidian pixel
OBSIDIAN_SPREAD = 40   # obsidian is nearly grey/purple; red cloth and diamond have a larger channel spread


# ---------------------------------------------------------------- PNG I/O (8-bit, non-interlaced)

def read_png(data):
    """Returns rows of (r, g, b, a) tuples. Palette/grey PNGs may use 1/2/4-bit depths."""
    assert data[:8] == b"\x89PNG\r\n\x1a\n"
    pos, idat, palette, alpha = 8, b"", None, None
    while pos < len(data):
        length, tag = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0 and (depth == 8 or ctype in (0, 3)), "unsupported PNG"
        elif tag == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif tag == b"tRNS":
            alpha = list(body)
        elif tag == b"IDAT":
            idat += body
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    bpp = max(1, channels * depth // 8)  # filter unit, in bytes
    stride = (width * channels * depth + 7) // 8
    raw, prev, rows, i = zlib.decompress(idat), None, [], 0
    for _ in range(height):
        f, line = raw[i], bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b = prev[x] if prev else 0
            c = prev[x - bpp] if prev and x >= bpp else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        prev = line
        if depth < 8:  # unpack 1/2/4-bit samples, high bits first
            per = 8 // depth
            line = bytearray((line[k // per] >> (8 - depth * (k % per + 1))) & ((1 << depth) - 1) for k in range(width))
            if ctype == 0:
                line = bytearray(v * 255 // ((1 << depth) - 1) for v in line)
        row = []
        for x in range(width):
            px = line[x * channels:(x + 1) * channels]
            if ctype == 3:
                idx = px[0]
                row.append(palette[idx] + ((alpha[idx] if alpha and idx < len(alpha) else 255),))
            elif ctype == 2:
                row.append(tuple(px) + (255,))
            elif ctype == 6:
                row.append(tuple(px))
            elif ctype == 0:
                row.append((px[0],) * 3 + (255,))
            else:
                row.append((px[0],) * 3 + (px[1],))
        rows.append(row)
    return rows


def write_png(path, pixels):
    height, width = len(pixels), len(pixels[0])
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in pixels)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


# ---------------------------------------------------------------- recipes

def lum(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def is_obsidian(px):
    return px[3] > 0 and max(px[:3]) <= OBSIDIAN_MAX and max(px[:3]) - min(px[:3]) <= OBSIDIAN_SPREAD


def recolor_obsidian(pixels, palette_source, lo, hi):
    """Maps obsidian pixels, by luminance (lo..hi = the obsidian range), onto the dark-to-light netherite palette."""
    palette = sorted((px for row in palette_source for px in row if px[3] > 200), key=lum)
    out = []
    for row in pixels:
        new = []
        for px in row:
            if not is_obsidian(px):
                new.append(px)
                continue
            t = min(1.0, max(0.0, (lum(px) - lo) / (hi - lo))) if hi > lo else 0.5
            f = t * (len(palette) - 1)
            a, b = palette[int(f)], palette[min(len(palette) - 1, int(f) + 1)]
            w = f - int(f)
            new.append(tuple(round(a[c] * (1 - w) + b[c] * w) for c in range(3)) + (px[3],))
        out.append(new)
    return out


# ---------------------------------------------------------------- floating shelf (drawn, 32x32)

SHELF = 32
OAK = [(0xC2, 0x9D, 0x62), (0xB8, 0x94, 0x5F), (0xAF, 0x8C, 0x57), (0xA2, 0x82, 0x4E)]
OAK_SEAM = (0x7E, 0x62, 0x37)
OAK_DARK = (0x5E, 0x48, 0x27)
BACK = (0x2A, 0x1C, 0x0F)
BACK_DEEP = (0x1C, 0x12, 0x09)
SPINES = [(0x8E, 0x2B, 0x2B), (0x2F, 0x4F, 0x8A), (0x3E, 0x6B, 0x3A), (0x6E, 0x4A, 0x2A),
          (0x5B, 0x34, 0x7A), (0x2E, 0x6E, 0x6E), (0x9A, 0x6A, 0x22), (0x7A, 0x24, 0x4F)]
ENCHANTED = [(0x9B, 0x4D, 0xD6), (0x3F, 0xB8, 0xC9)]
GOLD = (0xE0, 0xB8, 0x4A)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def canvas():
    return [[(0, 0, 0, 0)] * SHELF for _ in range(SHELF)]


def put(img, x, y, c):
    img[y][x] = tuple(c[:3]) + (255,)


def plank_rows(img, rng, y0, y1, seam_bottom=True, calm=False):
    """Oak plank strip: grain noise, lighter top row, dark seam on the bottom row, a few long grain streaks."""
    for y in range(y0, y1 + 1):
        for x in range(SHELF):
            if calm:  # grain runs along x: mostly one colour per row
                c = OAK[(y * 7 + y0) % 3] if rng.random() < 0.88 else OAK[3]
            else:
                c = rng.choice(OAK[:3]) if rng.random() < 0.7 else OAK[3]
            if y == y0:
                c = shade(c, 1.08)
            if seam_bottom and y == y1:
                c = OAK_SEAM
            put(img, x, y, c)
    for _ in range(3):
        y = rng.randint(y0 + 1, max(y0 + 1, y1 - 1))
        x = rng.randint(0, SHELF - 8)
        for dx in range(rng.randint(4, 9)):
            put(img, x + dx, y, OAK[3])


def book_row(img, rng, y0, y1):
    """One shelf of books of varied width and height over a dark back; lit left edge, shaded right edge."""
    for y in range(y0, y1 + 1):
        for x in range(1, SHELF - 1):
            put(img, x, y, BACK if y > y0 else BACK_DEEP)
    x, enchanted_left = 1, 1
    while x < SHELF - 1:
        w = min(rng.choice([2, 3, 3, 3, 4]), SHELF - 1 - x)
        if w < 2:
            break
        if rng.random() < 0.12:  # gap between books
            x += 1
            continue
        top = y0 + rng.choice([0, 1, 1, 2, 3])
        glow = bool(enchanted_left) and rng.random() < 0.18
        if glow:
            base = rng.choice(ENCHANTED)
            enchanted_left -= 1
        else:
            base = rng.choice(SPINES)
        band = rng.choice([None, top + 2, y1 - 3])  # gold title band
        for bx in range(x, x + w):
            for by in range(top, y1 + 1):
                c = shade(base, 1.25) if bx == x else shade(base, 0.62) if bx == x + w - 1 else base
                if by == top:
                    c = shade(c, 1.12)
                if band is not None and ((by in (band, band + 1) and x < bx < x + w - 1) or (by == band and w == 2)):
                    c = GOLD if by == band else shade(GOLD, 0.7)
                if glow and (bx + by) % 4 == 0 and by != top:
                    c = shade(c, 1.45)
                put(img, bx, by, c)
        x += w


def shelf_side(rng):
    img = canvas()
    plank_rows(img, rng, 0, 2)
    book_row(img, rng, 3, 14)
    plank_rows(img, rng, 15, 17)
    book_row(img, rng, 18, 28)
    plank_rows(img, rng, 29, 31, seam_bottom=False)
    for x in range(SHELF):
        put(img, x, 31, shade(img[31][x], 0.8))
    for y in range(SHELF):
        put(img, 0, y, OAK_DARK)
        put(img, SHELF - 1, y, OAK_DARK)
    return img


def shelf_top(rng):
    img = canvas()
    for i, y0 in enumerate(range(0, SHELF, 8)):
        plank_rows(img, rng, y0, y0 + 7, calm=True)
        jx = (11 + i * 13) % SHELF  # staggered butt joints
        for y in range(y0, y0 + 7):
            put(img, jx, y, OAK_SEAM)
    for k in range(SHELF):
        for x, y in ((k, 0), (k, SHELF - 1), (0, k), (SHELF - 1, k)):
            put(img, x, y, OAK_DARK)
    return img


def main(minecraft_jar):
    with zipfile.ZipFile(minecraft_jar) as mc:
        def vanilla(name):
            return read_png(mc.read(f"assets/minecraft/textures/block/{name}.png"))

        faces = {name: vanilla(f"enchanting_table_{name}") for name in ("top", "side", "bottom")}
        obsidian = [px[:3] for pixels in faces.values() for row in pixels for px in row if is_obsidian(px)]
        lo, hi = min(lum(px) for px in obsidian), max(lum(px) for px in obsidian)
        netherite = vanilla("netherite_block")
        for name, pixels in faces.items():
            write_png(OUT / f"library_base_{name}.png", recolor_obsidian(pixels, netherite, lo, hi))
    rng = random.Random(1974)  # side first, then top: both share this sequence
    write_png(OUT / "library_shelf_side.png", shelf_side(rng))
    write_png(OUT / "library_shelf_top.png", shelf_top(rng))
    print("textures written to", OUT)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
