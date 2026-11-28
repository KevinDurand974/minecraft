"""Emblem alternatives on the approved shield. Draft artifacts only."""
import ast
import base64
import copy
import json
import math
import os
import struct
import zlib
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
DARK='#243944'; METAL='#728e9c'; EDGE='#b4cdd0'; GOLD='#cfac70'; FACE='#3d5964'
CYAN='#76c8c5'; IVORY='#dce6d3'
# Reuse only the pure drawing helpers: do not execute the previous preview's
# top-level artifact/HTML generation or overwrite an already shared visual.
source=Path(__file__).with_name('preview_shield_redesign.py')
names={'box','plaque','wall','png_bytes','render','sprite_svg'}
tree=ast.parse(source.read_text(encoding='utf-8'))
helpers=ast.Module(body=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name in names],type_ignores=[])
exec(compile(helpers,str(source),'exec'),globals())
approved=json.loads((OUT/'shield-draft-12.json').read_text(encoding='utf-8'))['module']
clean=copy.deepcopy(approved)
for y in range(10,22):
    for x in range(10,22): clean[y][x]='#385674' if x<16 else '#2d4561'


def rect(p,x,y,X,Y,color):
    for j in range(y,Y):
        for i in range(x,X):p[j][i]=color


def hourglass():
    p=copy.deepcopy(clean)
    rect(p,11,10,21,11,GOLD);rect(p,11,21,21,22,GOLD)
    for y in range(11,21):
        inset=min(y-11,20-y)
        p[y][11+inset]=GOLD;p[y][20-inset]=GOLD
    for y,x,X in [(12,13,19),(13,14,18),(14,15,17)]:rect(p,x,y,X,y+1,IVORY)
    rect(p,15,15,17,17,CYAN)
    for y,x,X in [(18,15,17),(19,14,18),(20,12,20)]:rect(p,x,y,X,y+1,CYAN)
    return p


def rune():
    p=copy.deepcopy(clean)
    for mirror_x in (False,True):
        for mirror_y in (False,True):
            for x,y in [(10,10),(11,10),(12,10),(10,11),(10,12),(10,13)]:
                p[31-y if mirror_y else y][31-x if mirror_x else x]=CYAN
    for y,x,X in [(13,15,17),(14,14,18),(15,13,19),(16,13,19),(17,14,18),(18,15,17)]:
        rect(p,x,y,X,y+1,GOLD if y>=16 else IVORY)
    rect(p,15,15,17,17,'#a88c59')
    return p


def lock():
    p=copy.deepcopy(clean)
    rect(p,14,10,18,11,EDGE)
    rect(p,13,11,15,12,EDGE);rect(p,17,11,19,12,METAL)
    rect(p,12,12,14,15,EDGE);rect(p,18,12,20,15,METAL)
    rect(p,11,15,21,22,GOLD);rect(p,16,16,21,22,'#b8955d')
    rect(p,12,15,20,16,IVORY)
    rect(p,14,17,18,19,DARK);rect(p,15,19,17,21,DARK)
    rect(p,15,17,17,18,CYAN)
    return p


variants=[('Sablier de stase','Temps figé, silhouette simple et lisible. Laiton, sable ivoire et cyan.',hourglass()),
          ('Rune temporelle','Un noyau protégé par quatre attaches cyan. Plus abstrait et technologique.',rune()),
          ('Verrou','Protection immédiate : anse en acier et serrure cyan sur un verrou en laiton.',lock())]
cards=[]
for index,(title,description,image) in enumerate(variants):
    # Everything outside the replaced central 12x12 region must remain identical.
    assert all(image[y][x]==approved[y][x] for y in range(32) for x in range(32)
               if not(10<=x<22 and 10<=y<22))
    floor=plaque(image)
    svg=sprite_svg(image)
    (OUT/f'shield-emblem-13-{index}.svg').write_text(svg,encoding='utf-8')
    png=render(floor,25,50)
    (OUT/f'shield-emblem-13-{index}.png').write_bytes(png)
    badge='<span class="badge">Ma préférence</span>' if index==0 else ''
    cards.append(f'<article><header><span class="number">0{index+1}</span><h2>{title}</h2>{badge}</header>'
                 f'<div class="sprite">{svg}</div><p>{description}</p>'
                 f'<div class="inventory"><span>En inventaire</span><div class="slot">{svg}</div></div>'
                 f'<div class="block"><img alt="{title} sur le bloc" src="data:image/png;base64,{base64.b64encode(png).decode()}"></div></article>')
(OUT/'shield-emblems-13.json').write_text(json.dumps({name:image for name,_,image in variants},indent=2),encoding='utf-8')
html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Nouveaux emblèmes</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}h1{font-size:24px;margin:9px 0}h2{font-size:16px;margin:0}p{font-size:13px;line-height:1.65;color:var(--muted-foreground,#666)}.intro{max-width:760px}.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px;margin-top:22px}article{border:1px solid var(--border,#ddd);border-radius:9px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}header{padding:16px;min-height:96px}.number{font-size:11px;color:var(--muted-foreground,#666);display:block;margin-bottom:6px}.badge{display:inline-block;font-size:10px;border:1px solid var(--border,#ddd);padding:2px 6px;border-radius:4px;margin-top:7px}.sprite{display:flex;align-items:center;justify-content:center;background:#14212b;height:218px}.sprite svg{width:192px;height:192px;image-rendering:pixelated}article p{margin:14px 16px;min-height:63px}.inventory{margin:12px 16px;display:flex;align-items:center;justify-content:space-between;font-size:11px;color:var(--muted-foreground,#666)}.slot{padding:7px;background:#344453;border:2px solid #728e9c;line-height:0}.slot svg{width:32px;height:32px;image-rendering:pixelated}.block{display:flex;justify-content:center;background:#14212b;min-height:180px}.block img{width:100%;max-width:280px;object-fit:contain;image-rendering:pixelated}.note{border-left:3px solid var(--border,#ddd);padding:12px;font-size:12px;margin-top:20px}@media(max-width:700px){body{padding:14px}.grid{grid-template-columns:1fr}article p{min-height:0}.sprite{height:210px}}
</style><body><div class="eyebrow">TEMPORAL / PROTECTION · ÉTUDE DE L’EMBLÈME</div><h1>Le bouclier reste. L’horloge disparaît.</h1><p class="intro">Même forme validée, même bordure en acier et même bleu ardoise. Seule la zone centrale change : aucun cadran rond, aucune aiguille, aucune barre diagonale. Trois propositions sur le module et sur le bloc statique.</p><div class="grid">CARDS</div><p class="note">PREVIEW UNIQUEMENT — la silhouette et ses détails extérieurs sont conservés pixel pour pixel. L’orientation de pose reste identique à la proposition précédente. Aucune ressource du jeu remplacée, aucun build.</p></body></html>'''.replace('CARDS',''.join(cards))
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-shield-emblems-13.html'
path.write_text(html,encoding='utf-8')
print(path)
print('Three emblems. Approved shield unchanged outside central 12x12. Preview only.')
