"""Render the nine unchanged items into draft PNGs only. No production writes."""
import ast
import json
import math
import os
from pathlib import Path

TOOLS=Path(__file__).resolve().parent
OUT=TOOLS/'.machine-design-preview'
os.environ['TEMPORAL_RESOURCE_OUTPUT']=str(TOOLS/'.art-preview-resources')
from generate_resources import ASSETS, CLOCK_SIZE, MODULE_SIZE, save_png

# Reuse the textured cuboid rasterizer, without executing its contact-sheet
# generation or overwriting an older preview image.
tree=ast.parse((TOOLS/'preview_resources.py').read_text(encoding='utf-8'))
exec(compile(ast.Module(body=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name in {'project','triangle'}],type_ignores=[]),'preview_resources.py','exec'),globals())
W=H=224
focused=False
names=['clock_ticker','creative_clock_ticker','wrench',*[f'tier_{i}_accelerator' for i in range(1,6)],'creative_accelerator']
assets={name:(canvas,parts) for name,canvas,parts in ASSETS}
assert all(name in assets for name in names), [name for name in names if name not in assets]
for name in names:
    canvas,parts=assets[name]
    pixels=[(0,0,0,0)]*(W*H);depth=[-math.inf]*(W*H)
    for part in parts:
        x,y,z=part['from'];X,Y,Z=part['to']
        faces={
            'south':[(x,Y,Z),(x,y,Z),(X,y,Z),(X,Y,Z)],
            'north':[(X,Y,z),(X,y,z),(x,y,z),(x,Y,z)],
            'east':[(X,Y,Z),(X,y,Z),(X,y,z),(X,Y,z)],
            'west':[(x,Y,z),(x,y,z),(x,y,Z),(x,Y,Z)],
            'up':[(x,Y,z),(x,Y,Z),(X,Y,Z),(X,Y,z)],
            'down':[(x,y,Z),(x,y,z),(X,y,z),(X,y,Z)]}
        for face,vertices in faces.items():
            u,v,U,V=part['faces'][face]['uv'];uv=[(u,v),(u,V),(U,V),(U,v)]
            scale=CLOCK_SIZE if name in ('clock_ticker','creative_clock_ticker') else MODULE_SIZE if name.endswith('accelerator') else 1
            points=[project(vertex,W/2,H/2+7,scale) for vertex in vertices]
            light={'south':1,'east':.65,'up':1.15}.get(face,.5)
            for indices in [(0,1,2),(0,2,3)]:triangle([points[i] for i in indices],[uv[i] for i in indices],canvas,light)
    save_png(OUT/f'unchanged-{name}-26.png',pixels,W,H)
(OUT/'unchanged-items-26.json').write_text(json.dumps(names),encoding='utf-8')
print('Rendered 9 unchanged items; generator output redirected to draft directory; production resources untouched.')
