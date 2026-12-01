"""Builds the Friendly Enchanting Library block textures from vanilla textures (stdlib only, deterministic).

  library_base_top/side/bottom   enchanting_table_* with the obsidian recoloured with the netherite_block palette
                                 (red cloth and diamond details are kept untouched)
  library_shelf_side             bookshelf scaled down to 6x6 px, placed at the top-left of a 16x16 texture
                                 (the model maps the face with uv [0,0,6,6])
  library_shelf_top              oak_planks

Usage: python tools/generate_textures.py <minecraft client or merged jar>
  e.g. build/moddev/artifacts/minecraft-patched-26.1.2.126-merged.jar
"""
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


def downscale(pixels, size):
    """Area-average resize to size x size (source is square, a multiple is not required)."""
    n = len(pixels)
    out = []
    for y in range(size):
        row = []
        for x in range(size):
            y0, y1 = y * n // size, max(y * n // size + 1, (y + 1) * n // size)
            x0, x1 = x * n // size, max(x * n // size + 1, (x + 1) * n // size)
            cell = [pixels[j][i] for j in range(y0, y1) for i in range(x0, x1)]
            row.append(tuple(round(sum(p[c] for p in cell) / len(cell)) for c in range(4)))
        out.append(row)
    return out


def place(small, canvas=16):
    """Puts `small` at the top-left of a transparent canvas x canvas texture."""
    out = [[(0, 0, 0, 0)] * canvas for _ in range(canvas)]
    for y, row in enumerate(small):
        for x, px in enumerate(row):
            out[y][x] = px
    return out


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
        write_png(OUT / "library_shelf_side.png", place(downscale(vanilla("bookshelf"), 6)))
        write_png(OUT / "library_shelf_top.png", vanilla("oak_planks"))
    print("textures written to", OUT)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
