"""Two flat pixel-art upgrade directions. Draft-only; no resource generator/build."""
import os
from pathlib import Path
from machine_design_v2 import grid, rect

ROOT = Path(__file__).resolve().parent / '.machine-design-preview'
ROOT.mkdir(exist_ok=True)
NAMES = ['Expansion Matrix', 'Range Extender', 'Speed Booster', 'Creative Speed Booster', 'Efficiency Upgrade']
COLORS = ['#b68b49', '#448f8d', '#ba7344', '#9773b5', '#638b62']
DARK, STEEL, LIGHT, GOLD = '#253943', '#698592', '#c2d8da', '#d1ab6b'


def glyph(image, kind, color):
    if kind == 0:
        for x in [5,9]:
            for y in [5,9]: rect(image,x,y,x+2,y+2,color)
    elif kind == 1:
        for x,y in [(7,4),(8,4),(5,5),(10,5),(4,6),(11,6),(4,7),(11,7),(6,7),(9,7),(7,8),(8,8)]: image[y][x]=color
        rect(image,7,9,9,12,color)
    elif kind == 2:
        for x in [4,8]:
            for dx,dy in [(0,0),(1,1),(2,2),(1,3),(0,4)]: image[5+dy][x+dx]=color
    elif kind == 3:
        for x,y in [(4,6),(5,5),(6,5),(7,6),(8,7),(9,8),(10,9),(11,9),(12,8),(12,7),(12,6),(11,5),(10,5),(9,6),(8,7),(7,8),(6,9),(5,9),(4,8),(4,7)]: image[y][x]=color
    else:
        rect(image,5,5,11,11,color);rect(image,6,6,10,10,'#dce6de')
        rect(image,7,4,9,5,color);rect(image,7,8,9,9,color)


def ceramic(kind):
    p=grid()
    rect(p,3,3,13,13,STEEL);rect(p,4,2,12,14,STEEL)
    rect(p,4,3,12,13,'#dce6de');rect(p,3,4,13,12,'#dce6de')
    for x,y in [(3,3),(12,3),(3,12),(12,12)]: p[y][x]=DARK
    for x in [5,8,11]: rect(p,x,14,x+1,16,GOLD)
    glyph(p,kind,COLORS[kind])
    return p


def component(kind):
    p=grid()
    if kind == 0:
        # Ceramic memory tiles in a small open socket, no surrounding card.
        for x in [3,6,9,12]:
            rect(p,x,1,x+1,3,GOLD);rect(p,x,13,x+1,15,GOLD)
        rect(p,2,3,14,13,DARK)
        for x in [3,9]:
            for y in [4,9]:
                rect(p,x,y,x+4,y+3,STEEL)
                rect(p,x,y,x+3,y+2,'#b8d2d1')
    elif kind == 1:
        # Radio resonator, glyph and silhouette both read as reach.
        rect(p,4,12,12,14,STEEL);rect(p,5,11,11,12,LIGHT)
        rect(p,7,7,9,11,STEEL);rect(p,7,6,9,8,'#77c8bd')
        for x,y in [(4,7),(4,6),(5,5),(6,4),(9,4),(10,5),(11,6),(11,7),
                    (1,7),(1,6),(2,4),(3,3),(4,2),(5,1),(10,1),(11,2),(12,3),(13,4),(14,6),(14,7)]:
            p[y][x]='#65b6b0'
        for x in [5,10]: rect(p,x,14,x+1,16,GOLD)
    elif kind == 2:
        # Copper coil around a bright core, not another chevron card.
        rect(p,1,5,4,11,STEEL);rect(p,12,5,15,11,STEEL)
        rect(p,2,5,3,10,LIGHT);rect(p,13,5,14,10,LIGHT)
        rect(p,4,6,12,10,'#224351');rect(p,4,7,12,9,'#7ed4da')
        for x in [4,7,10]:
            rect(p,x,4,x+2,12,'#a8663d');rect(p,x,4,x+1,11,'#e1ab64')
        rect(p,5,12,6,15,GOLD);rect(p,10,12,11,15,GOLD)
    elif kind == 3:
        # Floating-looking but flat infinity core, held by two metal end caps.
        rect(p,1,5,3,11,STEEL);rect(p,13,5,15,11,STEEL)
        rect(p,2,6,4,10,LIGHT);rect(p,12,6,14,10,LIGHT)
        rect(p,4,6,12,10,'#39324f')
        glyph(p,3,'#c1a2e2')
        for x,y in [(5,5),(11,9),(8,7)]: p[y][x]='#ebdeed'
        rect(p,5,12,6,15,GOLD);rect(p,10,12,11,15,GOLD)
    else:
        # Small power cell with its minus, no frame or card behind it.
        rect(p,6,1,10,3,GOLD)
        rect(p,4,3,12,13,STEEL);rect(p,5,13,11,14,STEEL)
        rect(p,5,4,11,12,'#799b75')
        rect(p,5,4,6,11,'#bbd1a9')
        rect(p,6,7,10,9,DARK)
        rect(p,6,14,7,16,GOLD);rect(p,9,14,10,16,GOLD)
    return p


def svg(image):
    pixels=''.join(f'<rect x="{x}" y="{y}" width="1" height="1" fill="{c}"/>' for y,row in enumerate(image) for x,c in enumerate(row) if c)
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" shape-rendering="crispEdges" role="img">'+pixels+'</svg>'


rows=[]
all_images=[]
for key,fn in [('ceramic',ceramic),('components',component)]:
    cards=[]
    for i,name in enumerate(NAMES):
        image=fn(i);drawing=svg(image);all_images.append(image)
        (ROOT/f'upgrade-{key}-{i}.svg').write_text(drawing,encoding='utf-8')
        cards.append(f'<article><div class="stage">{drawing}</div><h3>{name}</h3><div class="inventory"><span>Inventaire ×2</span>{drawing}</div></article>')
    rows.append('<div class="grid">'+''.join(cards)+'</div>')

html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Deux pistes pour les upgrades</title>
<style>*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:24px;margin:8px 0}h2{font-size:19px;margin:28px 0 8px}p{font-size:13px;line-height:1.6;color:var(--muted-foreground,#666);max-width:780px}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}.grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:10px}.grid article{border:1px solid var(--border,#ddd);border-radius:8px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{background:#14212b;height:145px;display:flex;align-items:center;justify-content:center}.stage svg{width:112px;height:112px}.grid h3{font-size:12px;min-height:30px;margin:12px 10px 4px}.inventory{display:flex;align-items:center;justify-content:space-between;gap:6px;margin:8px 10px 12px}.inventory span{font-size:10px;color:var(--muted-foreground,#666)}.inventory svg{width:32px;height:32px;background:#14212b;flex-shrink:0}svg{image-rendering:pixelated}.note{border-left:3px solid var(--border,#ddd);padding:8px 14px;margin-top:24px;font-size:12px}@media(max-width:720px){body{padding:16px}.grid{grid-template-columns:repeat(3,minmax(0,1fr))}.stage{height:120px}.stage svg{width:96px;height:96px}}@media(max-width:420px){.grid{grid-template-columns:repeat(2,minmax(0,1fr))}}</style>
<body><div class="eyebrow">TEMPORAL / UPGRADES UNIQUEMENT</div><h1>Changer de silhouette, pas juste de couleur</h1><p>Deux nouvelles pistes, toutes deux <b>en pixel art plat, sans relief</b>. Les machines, les Links et l’interface validés ne changent pas. Les miniatures montrent aussi la lecture dans l’inventaire.</p>
<h2>A — Inserts en céramique</h2><p>Une petite puce claire, des coins en acier et des contacts en laiton. Le fond ivoire reprend le cadran de la clock : plus lumineux et moins « carte noire encadrée ».</p>ROW_A
<h2>B — De vrais composants distincts</h2><p><b>Ma préférence.</b> Mémoire, antenne, bobine de cuivre, cœur infini et cellule d’énergie. Chaque upgrade se reconnaît à sa silhouette avant même sa couleur ; aucune plaque rectangulaire derrière.</p>ROW_B
<p class="note">PROPOSITIONS À VALIDER — sprites originaux 16×16. Aucun changement de fonctionnement, aucune ressource du mod remplacée, aucun build. A et B peuvent aussi être mélangés si une pièce fonctionne mieux dans l’autre famille.</p></body></html>'''
html=html.replace('ROW_A',rows[0]).replace('ROW_B',rows[1])
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-upgrades-options-04.html'
path.write_text(html,encoding='utf-8')
print(path)
print('10 flat proposals; production assets untouched; no build')
