"""Builds the mod's block textures from vanilla (and Cyclic) textures (stdlib only, deterministic).

  compressed_cobblestone          vanilla cobblestone, a touch darker, outlines a bit stronger, black edge outline
  compressed_sandstone(_top/_bottom)  same treatment on the vanilla sandstone faces
  gem_obsidian_block              vanilla netherite block, recoloured with Cyclic's crystallized obsidian palette, black edge outline

Usage: python tools/generate_textures.py <minecraft client or merged jar> <cyclic jar>
  e.g. build/moddev/artifacts/minecraft-patched-26.1.2.126-merged.jar run-compat/mods/cyclic-26.1.2-1.14.2.jar
"""
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/forgingtier/textures/block"

DARKEN = 0.96          # whole texture
OUTLINE_DARKEN = 0.90  # extra, on the darkest tones (the outlines between stones)
EDGE_DARKEN = 0.45     # 1px dark outline along the block edges
OUTLINE_SHARE = 0.30   # darkest 30% of the luminance range counts as outline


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


def compressed(pixels):
    """Slightly darker, darkest tones (outlines) pushed a bit further, and a near-black 1px frame on the edges."""
    values = [lum(px) for row in pixels for px in row if px[3]]
    lo, hi = min(values), max(values)
    threshold = lo + OUTLINE_SHARE * (hi - lo)
    out = []
    last = len(pixels) - 1
    for y, row in enumerate(pixels):
        new = []
        for x, (r, g, b, a) in enumerate(row):
            k = DARKEN * (OUTLINE_DARKEN if lum((r, g, b)) <= threshold else 1.0)
            if x in (0, len(row) - 1) or y in (0, last):
                k = EDGE_DARKEN
            new.append((round(r * k), round(g * k), round(b * k), a))
        out.append(new)
    return out


def gradient_map(pixels, source):
    """Keeps the shading of `pixels` but takes its colours from `source`, dark to light."""
    palette = sorted((px for row in source for px in row if px[3] > 200), key=lum)
    values = [lum(px) for row in pixels for px in row]
    lo, hi = min(values), max(values)
    out = []
    for row in pixels:
        new = []
        for px in row:
            t = (lum(px) - lo) / (hi - lo) if hi > lo else 0.5
            f = t * (len(palette) - 1)
            a, b = palette[int(f)], palette[min(len(palette) - 1, int(f) + 1)]
            w = f - int(f)
            new.append(tuple(round(a[c] * (1 - w) + b[c] * w) for c in range(3)) + (px[3],))
        out.append(new)
    return out


def edge_outline(pixels):
    """Near-black 1px frame along the block edges."""
    last = len(pixels) - 1
    return [[tuple(round(c * EDGE_DARKEN) for c in px[:3]) + (px[3],)
             if x in (0, len(row) - 1) or y in (0, last) else px
             for x, px in enumerate(row)] for y, row in enumerate(pixels)]


def main(minecraft_jar, cyclic_jar):
    with zipfile.ZipFile(minecraft_jar) as mc, zipfile.ZipFile(cyclic_jar) as cy:
        def vanilla(name):
            return read_png(mc.read(f"assets/minecraft/textures/block/{name}.png"))

        write_png(OUT / "compressed_cobblestone.png", compressed(vanilla("cobblestone")))
        write_png(OUT / "compressed_sandstone.png", compressed(vanilla("sandstone")))
        write_png(OUT / "compressed_sandstone_top.png", compressed(vanilla("sandstone_top")))
        write_png(OUT / "compressed_sandstone_bottom.png", compressed(vanilla("sandstone_bottom")))
        gem = read_png(cy.read("assets/cyclic/textures/item/gem_obsidian.png"))
        write_png(OUT / "gem_obsidian_block.png", edge_outline(gradient_map(vanilla("netherite_block"), gem)))
    print("textures written to", OUT)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
