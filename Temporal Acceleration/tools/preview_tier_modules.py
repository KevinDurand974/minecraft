"""Flat chrono-core cartridge proposal. Preview-only: no game resource writes."""
import math
import os
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
OUT.mkdir(exist_ok=True)
DARK='#243944';METAL='#728e9c';EDGE='#b4cdd0'
TIERS=[('#dba16e','#f0c49a','#a46d48'),('#76c8d8','#c1e6e5','#428caa'),
       ('#87be91','#c4dfab','#4d8d72'),('#b59ad1','#e3d2ec','#7a69aa'),
       ('#d7bd71','#f0dfaa','#a68a48'),('#c6a8e0','#f0deee','#8b74ae')]


def rect(p,x,y,X,Y,c):
    for j in range(y,Y):
        for i in range(x,X):p[j][i]=c


def sprite(tier):
    accent,light,shadow=TIERS[tier]
    p=[[None]*32 for _ in range(32)]
    # No feet: the housing and its core share the exact 16,16 sprite center.
    rect(p,7,3,25,29,DARK);rect(p,5,5,27,27,DARK)
    rect(p,7,4,25,5,EDGE)
    rect(p,6,6,7,26,METAL);rect(p,25,6,26,26,METAL)
    rect(p,7,27,25,28,METAL)
    # Tier indicator uses the same count/color language as the original items.
    count=tier+1 if tier<5 else 5
    for i in range(count):
        x=17-2*count+4*i
        rect(p,x,6,x+2,8,accent if tier<5 else TIERS[i][0])
    polygon=[(12,9),(20,9),(24,13),(24,19),(20,23),(12,23),(8,19),(8,13)]
    def inside(x,y):
        hit=False
        for (ax,ay),(bx,by) in zip(polygon,polygon[1:]+polygon[:1]):
            if (ay>y)!=(by>y) and x<(bx-ax)*(y-ay)/(by-ay)+ax:hit=not hit
        return hit
    for y in range(8,24):
        for x in range(8,24):
            if not inside(x+.5,y+.5):continue
            border=not all(inside(x+.5+dx,y+.5+dy) for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)])
            p[y][x]=(EDGE if x<16 else METAL) if border else '#172c3b'
    if tier<5:
        # A split-facet chrono core, no clock, no dial, no thick 3D sculpture.
        for y in range(11,21):
            for x in range(11,21):
                dx,dy=x+.5-16,y+.5-16
                if abs(dx)/4.3+abs(dy)/5.3<=1:
                    p[y][x]=light if dx<0 and dy<0 else accent if dx<0 else shadow
        rect(p,15,13,16,15,light)
        # Thin resonator traces retain a machine-module identity.
        rect(p,8,15,10,17,accent);rect(p,22,15,24,17,accent)
    else:
        points=[(16+6.2*math.cos(t*math.tau/256),16+3.8*math.sin(2*t*math.tau/256)) for t in range(256)]
        for y in range(11,21):
            for x in range(9,23):
                if min((x+.5-X)**2+(y+.5-Y)**2 for X,Y in points)<.75:
                    p[y][x]=light if y<16 else accent
    # Mirror the entire inset, including its rim and highlights, not just its bounds.
    # Unequal left/right shading made an equal-width cavity look off-center.
    for y in range(8,24):
        for x in range(8,16):
            p[y][31-x]=p[y][x]
    assert all(p[y][x]==p[y][31-x] for y in range(8,24) for x in range(8,24))
    points=[(x,y) for y,row in enumerate(p) for x,c in enumerate(row) if c]
    assert min(x for x,y in points)+max(x for x,y in points)==31
    assert min(y for x,y in points)+max(y for x,y in points)==31
    assert all(c is None for row in p[29:] for c in row)
    return p


def svg(p):
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges" role="img">'+''.join(f'<rect x="{x}" y="{y}" width="1" height="1" fill="{c}"/>' for y,row in enumerate(p) for x,c in enumerate(row) if c)+'</svg>'


cards=[]
for tier in range(6):
    image=svg(sprite(tier));(OUT/f'tier-module-30-{tier}.svg').write_text(image,encoding='utf-8')
    title=f'Tier {tier+1}' if tier<5 else 'Creative'
    note=f'{tier+1} repère'+('s' if tier else '')+' · cœur chronal facetté' if tier<5 else 'Cœur infini · repères multicolores'
    cards.append(f'<article><div class="stage">{image}</div><h2>{title}</h2><p>{note}</p><div class="inventory">En inventaire <span>{image}</span></div></article>')
page='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Modules temporels</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:25px;margin:9px 0}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}p{font-size:13px;color:var(--muted-foreground,#666);line-height:1.65}.intro{max-width:800px}.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px;margin:22px 0}article{border:1px solid var(--border,#ddd);border-radius:8px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{display:flex;align-items:center;justify-content:center;height:202px;background:#14212b}.stage svg{width:174px;height:174px;image-rendering:pixelated}h2{font-size:15px;margin:13px 15px 5px}article p{font-size:12px;margin:0 15px 12px}.inventory{display:flex;align-items:center;justify-content:space-between;margin:0 15px 15px;font-size:11px;color:var(--muted-foreground,#666)}.inventory span{background:#344453;padding:5px;border:1px solid #728e9c;line-height:0}.inventory svg{width:32px;height:32px;image-rendering:pixelated}.note{font-size:12px;border-left:3px solid var(--border,#ddd);padding:12px}@media(max-width:660px){body{padding:14px}.grid{grid-template-columns:repeat(2,minmax(0,1fr))}.stage{height:180px}.stage svg{width:150px;height:150px}}
</style><body><div class="eyebrow">TEMPORAL / MODULES TIER 1–5 & CREATIVE</div><h1>Des cartouches à cœur chronal</h1><p class="intro">Finis les gros assemblages 3D : <b>six sprites plats 32×32</b>, <b>recentrés et sans pieds</b>, avec un intérieur parfaitement symétrique et la finesse des upgrades. Chaque tier conserve sa couleur et son nombre de repères. Le cœur devient un petit résonateur facetté ; le créatif garde un infini bien lisible.</p><div class="grid">CARDS</div><p class="note">PREVIEW UNIQUEMENT — aucun changement des recettes, vitesses, zones ou réglages. Ni ressource du jeu remplacée ni build de cette proposition. Les autres designs validés sont conservés.</p></body></html>'''.replace('CARDS',''.join(cards))
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-tier-modules-30.html'
path.write_text(page,encoding='utf-8')
print(path)
