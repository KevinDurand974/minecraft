"""Deterministic software turntable contact sheet (not a Minecraft screenshot)."""
import math
import os
import sys
from pathlib import Path

# Draft art never overwrites the game's packaged resources before the user approves it.
os.environ["TEMPORAL_RESOURCE_OUTPUT"] = str(Path(__file__).resolve().parent / ".art-preview-resources")
from generate_resources import ASSETS, TIERS, CLOCK_SIZE, MODULE_SIZE, save_png

focused = "--protection" in sys.argv
orbit_angle = float(sys.argv[sys.argv.index("--angle")+1]) if "--angle" in sys.argv else 55
if focused:
    order = ("protection_module", "temporal_protector", "clock_ticker", "wrench")
    assets = [next(a for a in ASSETS if a[0] == name) for name in order]
else:
    assets = sorted(ASSETS, key=lambda a: (a[0] != "clock_ticker", a[0] != "wrench", a[0]))
CELL, COLUMNS = (320, 2) if focused else (224, 4)
W, H = CELL*COLUMNS, CELL*math.ceil(len(assets)/COLUMNS)
pixels = [(12, 18, 27, 255)] * (W * H)
depth = [-math.inf] * (W * H)


def project(p, cx, cy, scale=1):
    x, y, z = [(v-8)*scale for v in p]
    unit = 11 if focused else 9
    return cx+(x-.45*z)*unit, cy+(-y+.22*z)*unit, z+.45*x+.22*y


def triangle(points, uv, canvas, light):
    a, b, c = points
    denom = (b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
    if abs(denom) < .001: return
    for y in range(max(0, int(min(p[1] for p in points))), min(H, math.ceil(max(p[1] for p in points)))):
        for x in range(max(0, int(min(p[0] for p in points))), min(W, math.ceil(max(p[0] for p in points)))):
            aa = ((b[1]-c[1])*(x+.5-c[0])+(c[0]-b[0])*(y+.5-c[1]))/denom
            bb = ((c[1]-a[1])*(x+.5-c[0])+(a[0]-c[0])*(y+.5-c[1]))/denom
            cc = 1-aa-bb
            if min(aa, bb, cc) < 0: continue
            z = aa*a[2]+bb*b[2]+cc*c[2]
            idx = y*W+x
            if z <= depth[idx]: continue
            u = min(63, max(0, int((aa*uv[0][0]+bb*uv[1][0]+cc*uv[2][0])*4)))
            v = min(63, max(0, int((aa*uv[0][1]+bb*uv[1][1]+cc*uv[2][1])*4)))
            rgba = canvas.pixels[v*64+u]
            pixels[idx] = (*[min(255, int(c*light)) for c in rgba[:3]], 255)
            depth[idx] = z


for index, (name, canvas, parts) in enumerate(assets):
    ox, oy = (index % COLUMNS)*CELL, (index // COLUMNS)*CELL
    color = TIERS[int(name[5])-1][0] if name.startswith("tier_") else (85, 207, 255)
    for y in range(oy+8, oy+CELL-8):
        for x in range(ox+8, ox+CELL-8):
            edge = x in (ox+8, ox+CELL-9) or y in (oy+8, oy+CELL-9)
            pixels[y*W+x] = (*color, 255) if edge else (21, 30, 42, 255)
    for part in parts:
        x0, y0, z0 = part["from"]
        x1, y1, z1 = part["to"]
        faces = {
            "south": [(x0,y1,z1), (x0,y0,z1), (x1,y0,z1), (x1,y1,z1)],
            "north": [(x1,y1,z0), (x1,y0,z0), (x0,y0,z0), (x0,y1,z0)],
            "east": [(x1,y1,z1), (x1,y0,z1), (x1,y0,z0), (x1,y1,z0)],
            "west": [(x0,y1,z0), (x0,y0,z0), (x0,y0,z1), (x0,y1,z1)],
            "up": [(x0,y1,z0), (x0,y1,z1), (x1,y1,z1), (x1,y1,z0)],
            "down": [(x0,y0,z1), (x0,y0,z0), (x1,y0,z0), (x1,y0,z1)],
        }
        for face, vertices in faces.items():
            u0,v0,u1,v1 = part["faces"][face]["uv"]
            coords = [(u0,v0), (u0,v1), (u1,v1), (u1,v0)]
            if "preview_orbit" in part:
                angle = math.radians(orbit_angle + part["preview_orbit"])
                sine, cosine = math.sin(angle), math.cos(angle)
                vertices = [(8 + 4.3*sine + .8*(x-8)*cosine + .8*(z-8)*sine,
                             9 + .8*(y-8),
                             8 + 4.3*cosine - .8*(x-8)*sine + .8*(z-8)*cosine)
                            for x, y, z in vertices]
            pts = [project(v, ox+CELL/2, oy+CELL/2+7, CLOCK_SIZE if name in ("clock_ticker", "creative_clock_ticker") else MODULE_SIZE if name.endswith("accelerator") or name == "protection_module" else 1) for v in vertices]
            light = {"south":1, "east":.65, "up":1.15}.get(face, .5)
            for ids in [(0,1,2), (0,2,3)]: triangle([pts[i] for i in ids], [coords[i] for i in ids], canvas, light)
    # Unambiguous tier count below the model, mirroring its physical status LEDs.
    if name.startswith("tier_"):
        tier = int(name[5])
        for i in range(tier):
            for y in range(oy+198, oy+202):
                for x in range(ox+112-tier*6+i*12, ox+120-tier*6+i*12): pixels[y*W+x] = (*color,255)

path = Path(__file__).resolve().parent / ("protection-preview.png" if focused else "art-preview.png")
if "--output" in sys.argv: path = Path(sys.argv[sys.argv.index("--output")+1])
save_png(path, pixels, W, H)
print(path)
