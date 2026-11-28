"""Direction B, disciplined flat pixel art with measured centering. Preview only."""
import math
import os
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
OUT.mkdir(exist_ok=True)
DARK='#243944'; METAL='#728e9c'; EDGE='#b4cdd0'; GOLD='#cfac70'


class Sprite:
    def __init__(self): self.p=[[None]*32 for _ in range(32)]
    def rect(self,x,y,X,Y,c):
        for j in range(y,Y):
            for i in range(x,X): self.p[j][i]=c
    def pin(self,x,y,Y): self.rect(x,y,x+2,Y,GOLD)
    def bounds(self):
        pts=[(x,y) for y,row in enumerate(self.p) for x,c in enumerate(row) if c]
        return min(x for x,y in pts),min(y for x,y in pts),max(x for x,y in pts),max(y for x,y in pts)
    def center(self):
        x,y,X,Y=self.bounds()
        assert (X-x+1)%2==0 and (Y-y+1)%2==0, ('Even pixel extents required',self.bounds())
        dx=(31-x-X)//2;dy=(31-y-Y)//2
        q=[[None]*32 for _ in range(32)]
        for j,row in enumerate(self.p):
            for i,c in enumerate(row):
                if c: q[j+dy][i+dx]=c
        self.p=q
        x,y,X,Y=self.bounds();assert x+X==31 and y+Y==31
        return self


def memory():
    a=Sprite()
    for x in [6,12,18,24]: a.pin(x,1,5);a.pin(x,27,31)
    a.rect(3,5,29,27,DARK)
    a.rect(4,5,28,6,METAL);a.rect(4,26,28,27,METAL)
    a.rect(4,6,5,26,METAL);a.rect(27,6,28,26,METAL)
    for x in [7,18]:
        for y in [9,18]:
            a.rect(x-1,y-1,x+8,y+6,METAL)
            a.rect(x,y,x+7,y+5,'#b4cfcb')
            a.rect(x,y,x+7,y+1,'#deebe0')
    return a.center()


def antenna():
    a=Sprite()
    # Exact reflection about x=15.5, without a shifted two-pixel brush.
    for y in range(3,17):
        for x in range(16):
            r=math.hypot(x-15.5,y-16)
            if (10<=r<12 or 5<=r<7) and y<15:
                a.p[y][x]=a.p[y][31-x]='#73bdb6'
    a.rect(14,14,18,18,'#a4dad0')
    a.rect(15,18,17,23,METAL)
    a.rect(7,23,25,27,DARK);a.rect(8,23,24,26,METAL)
    a.rect(8,23,24,24,EDGE)
    a.pin(10,27,30);a.pin(20,27,30)
    # The uppermost arc lands at row 5, so total height is even (5..29).
    # Trim the pins by one pixel to make the actual footprint 5..28 (24 pixels).
    for x in [10,11,20,21]: a.p[29][x]=None
    return a.center()


def coil():
    a=Sprite()
    a.rect(3,11,29,23,DARK)
    for x in [4,25]:
        a.rect(x,12,x+3,22,METAL);a.rect(x,12,x+1,21,EDGE)
    a.rect(7,15,25,19,'#79c8cc')
    # Equal winding width and spacing, all on the same top/bottom baselines.
    for x in [8,14,20]:
        a.rect(x,8,x+4,25,'#a96f43')
        a.rect(x,9,x+3,24,'#d9a262')
        a.rect(x,9,x+1,23,'#ebc384')
    a.pin(9,25,28);a.pin(21,25,28)
    return a.center()


def infinity():
    a=Sprite()
    a.rect(3,11,29,23,DARK)
    for x in [4,25]:
        a.rect(x,12,x+3,22,METAL);a.rect(x,12,x+1,21,EDGE)
    # Feet are behind the glyph, never painted over its lower loops.
    a.rect(9,22,11,25,METAL);a.rect(21,22,23,25,METAL)
    a.pin(9,25,29);a.pin(21,25,29)
    # Two balanced loops, a narrow crossing, no thick pale outer halo.
    pts=[]
    for n in range(512):
        t=n*math.tau/512
        pts.append((16+9*math.cos(t),17+6.5*math.sin(2*t)))
    for y in range(8,25):
        for x in range(4,28):
            d=min((x+.5-X)**2+(y+.5-Y)**2 for X,Y in pts)
            if d<1.3: a.p[y][x]='#b698d0' if y>=16 else '#d3bde4'
    symbol=[(x,y) for y,row in enumerate(a.p) for x,c in enumerate(row) if c in ('#b698d0','#d3bde4')]
    assert (min(y for x,y in symbol)+max(y for x,y in symbol)+1)/2 == 17, 'Infinity must be vertically centered between its metal end caps'
    a.center()
    # Shorten only the two feet by one native pixel. Keep the body and glyph
    # exactly where approved, rather than shifting them to recenter a new bbox.
    bottom=a.bounds()[3]
    removed=0
    for x,c in enumerate(a.p[bottom]):
        if c==GOLD: a.p[bottom][x]=None;removed+=1
    assert removed==4, 'One row removed from each two-pixel-wide foot'
    return a


def cell():
    a=Sprite()
    a.rect(12,2,20,5,GOLD)
    a.rect(8,5,24,25,DARK);a.rect(10,4,22,27,DARK)
    a.rect(9,6,23,25,METAL);a.rect(10,5,22,6,EDGE)
    a.rect(10,7,22,24,'#7f9e79')
    a.rect(10,7,12,24,'#b4cda1')
    a.rect(12,13,20,17,DARK)
    a.rect(13,14,19,16,'#d2e3bf')
    a.pin(12,27,30);a.pin(18,27,30)
    return a.center()


NAMES=['Expansion Matrix','Range Extender','Speed Booster','Creative Speed Booster','Efficiency Upgrade']
ARTS=[memory(),antenna(),coil(),infinity(),cell()]


def svg(a):
    pixels=''.join(f'<rect x="{x}" y="{y}" width="1" height="1" fill="{c}"/>' for y,row in enumerate(a.p) for x,c in enumerate(row) if c)
    x,y,X,Y=a.bounds()
    guides=f'<g class="guides" fill="none" stroke="#f19283" stroke-width=".12"><path d="M16 0V32M0 16H32"/><rect x="{x}" y="{y}" width="{X-x+1}" height="{Y-y+1}" stroke-dasharray=".5 .5"/></g>'
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges" role="img">'+pixels+guides+'</svg>'


cards=[]
for i,(name,a) in enumerate(zip(NAMES,ARTS)):
    drawing=svg(a)
    (OUT/f'upgrade-polished-{i}.svg').write_text(drawing,encoding='utf-8')
    cards.append(f'<article><div class="stage">{drawing}</div><h3>{name}</h3><div class="small"><span>Inventaire ×2</span>{drawing}</div></article>')
html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Upgrades recentrés</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:24px;margin:8px 0}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}p{font-size:13px;line-height:1.6;color:var(--muted-foreground,#666);max-width:760px}.grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px;margin:22px 0}.grid article{border:1px solid var(--border,#ddd);border-radius:8px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{height:176px;display:flex;align-items:center;justify-content:center;background:#14212b}.stage svg{width:160px;height:160px}svg{image-rendering:pixelated}h3{font-size:13px;margin:14px 12px 6px;min-height:32px}.small{display:flex;justify-content:space-between;align-items:center;gap:8px;margin:12px}.small span{font-size:10px;color:var(--muted-foreground,#666)}.small svg{width:32px;height:32px;background:#14212b;flex-shrink:0}.guides{display:none}.show-guides .stage .guides{display:inline}button{padding:8px 12px;background:var(--secondary,#eee);color:var(--secondary-foreground,#222);border:1px solid var(--border,#ddd);border-radius:5px;cursor:pointer}button:hover{background:var(--accent,#ddd);color:var(--accent-foreground,#111)}.note{padding:12px;border-left:3px solid var(--border,#ddd);font-size:12px}@media(max-width:850px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:500px){body{padding:14px}.grid{grid-template-columns:repeat(2,minmax(0,1fr))}.stage{height:152px}.stage svg{width:128px;height:128px}}
</style><body><div class="eyebrow">TEMPORAL / PISTE B · COMPOSITION CORRIGÉE</div><h1>Moins de bruit, des formes alignées</h1><p>Les cinq sprites ont été repris avec des espacements réguliers, des contacts alignés et une palette simplifiée. Les ondes sont symétriques ; la bobine et le cœur infini partagent les mêmes attaches. <b>Le créatif conserve l’alignement du symbole et des attaches ; seuls ses deux pieds ont été raccourcis d’un pixel.</b></p><button id="guides" type="button" aria-pressed="false">Afficher les repères de centrage</button><div class="grid">CARDS</div><p class="note">APERÇU UNIQUEMENT — les repères montrent les axes communs et les limites des pixels visibles, pas seulement le cadre du SVG. Sprites plats ; machines, Links et UI inchangés. Aucune ressource du mod remplacée, aucun build.</p><script>document.querySelector('#guides').onclick=function(){const on=document.body.classList.toggle('show-guides');this.setAttribute('aria-pressed',String(on));this.textContent=on?'Masquer les repères de centrage':'Afficher les repères de centrage'};</script></body></html>'''.replace('CARDS',''.join(cards))
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-upgrades-polish-10.html'
path.write_text(html,encoding='utf-8')
print(path)
for name,a in zip(NAMES,ARTS):
    x,y,X,Y=a.bounds();print(f'{name}: visible center ({(x+X+1)/2:g}, {(y+Y+1)/2:g}) / (16,16)')
