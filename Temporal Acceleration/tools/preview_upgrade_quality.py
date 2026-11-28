"""Higher-quality direction B: original 32x32 flat sprites; preview only."""
import os
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
OUT.mkdir(exist_ok=True)
S=32
DARK='#1c2e39'; SHADOW='#354f5e'; STEEL='#6d8998'; EDGE='#a6c1c9'; LIGHT='#d3e6e4'
BRASS='#aa7745'; GOLD='#d1aa68'; GOLD_LIGHT='#edd29b'


class Art:
    def __init__(self): self.p=[[None]*S for _ in range(S)]
    def rect(self,x,y,X,Y,c):
        for j in range(max(0,y),min(S,Y)):
            for i in range(max(0,x),min(S,X)): self.p[j][i]=c
    def line(self,x,y,X,Y,c,width=1):
        n=max(abs(X-x),abs(Y-y),1)
        for i in range(n+1):
            a=round(x+(X-x)*i/n);b=round(y+(Y-y)*i/n)
            self.rect(a,b,a+width,b+width,c)
    def pin(self,x,y,h=4):
        self.rect(x,y,x+2,y+h,BRASS);self.rect(x,y,x+1,y+h-1,GOLD_LIGHT)
    def frame(self,x,y,X,Y):
        self.rect(x,y,X,Y,DARK);self.rect(x+1,y+1,X-1,Y-1,STEEL)
        self.rect(x+1,y+1,X-1,y+2,EDGE);self.rect(x+1,y+2,x+2,Y-1,EDGE)
        self.rect(x+2,Y-2,X-1,Y-1,SHADOW)
    def bolt(self,x,y):
        self.rect(x,y,x+2,y+2,SHADOW);self.rect(x,y,x+1,y+1,LIGHT)


def memory():
    a=Art()
    for x in [6,11,18,23]: a.pin(x,1,4);a.pin(x,27,4)
    a.rect(4,5,28,27,DARK);a.rect(3,7,29,25,DARK)
    a.rect(5,5,27,6,EDGE);a.rect(4,6,5,26,STEEL)
    a.rect(5,6,27,26,'#294550')
    # Fine printed copper tracks stay behind four generous ceramic memory banks.
    for y in [8,15,23]: a.rect(6,y,26,y+1,'#7c704b')
    a.rect(15,7,16,25,'#7c704b');a.rect(16,10,17,21,'#658375')
    for x in [7,18]:
        for y in [9,18]:
            a.rect(x-1,y-1,x+8,y+6,DARK)
            a.rect(x,y,x+7,y+5,STEEL)
            a.rect(x,y,x+7,y+1,LIGHT)
            a.rect(x,y+1,x+6,y+4,'#b7d4d0')
            a.rect(x+1,y+1,x+5,y+3,'#d7e6db')
            a.rect(x+6,y+1,x+7,y+5,'#53727f')
    a.bolt(5,7);a.bolt(25,24)
    return a


def antenna():
    a=Art()
    # Deliberately open, symmetric waves: identifiable even at inventory size.
    waves=[[(2,14),(2,11),(4,7),(7,4),(11,2)],[(7,14),(7,12),(9,9),(12,7)]]
    for points in waves:
        for mirror in [False,True]:
            pts=[(31-x if mirror else x,y) for x,y in points]
            for (x,y),(X,Y) in zip(pts,pts[1:]):
                a.line(x,y+1,X,Y+1,'#285a66',2)
                a.line(x,y,X,Y,'#66bfb8',2)
            x,y=pts[-1];a.rect(x,y,x+2,y+1,'#c3ece0')
    a.rect(14,13,18,23,DARK);a.rect(14,13,16,23,STEEL)
    a.rect(15,15,16,22,EDGE)
    a.rect(13,11,19,15,'#357b82');a.rect(14,10,18,14,'#6bc9bd')
    a.rect(14,10,17,11,'#c6eee1')
    a.frame(7,22,25,27);a.rect(9,23,23,24,LIGHT)
    a.rect(10,25,22,26,'#4c737b')
    a.pin(10,27);a.pin(20,27)
    return a


def coil():
    a=Art()
    # Core and end caps are common visual language with the infinity component.
    a.rect(4,12,28,21,DARK)
    a.rect(7,14,25,19,'#397280');a.rect(7,15,25,17,'#b4e8df')
    for x in [3,25]:
        a.frame(x,10,x+4,23);a.rect(x+1,12,x+2,20,LIGHT)
    for x in [8,14,20]:
        a.rect(x,9,x+4,24,'#784833')
        a.rect(x,10,x+1,23,'#ba7c46')
        a.rect(x+1,8,x+3,24,'#d49d59')
        a.rect(x+1,9,x+2,21,'#f0cb87')
        a.rect(x+2,20,x+4,24,'#9f643d')
        a.rect(x+1,23,x+3,25,'#784833')
    a.pin(10,25,5);a.pin(22,25,5)
    return a


def infinity():
    import math
    a=Art()
    a.rect(4,13,28,21,DARK)
    a.rect(6,14,26,20,'#39334e')
    for x in [3,25]:
        a.frame(x,11,x+4,23);a.rect(x+1,13,x+2,21,LIGHT)
    # Continuous lemniscate, hand-sized to the same metal end caps as the coil.
    points=[]
    for i in range(240):
        t=i*2*math.pi/239
        points.append((round(15.5+9.5*math.cos(t)),round(16+5.5*math.sin(2*t))))
    for x,y in points: a.rect(x-1,y,x+2,y+3,'#594570')
    for x,y in points: a.rect(x-1,y-1,x+2,y+1,'#b593d0')
    for x,y in points:
        if y<16: a.rect(x,y-1,x+1,y,'#e5d3ec')
    # Center crossing has an unbroken highlight, rather than an ambiguous knot.
    a.line(13,14,18,19,'#dbbde9',2)
    a.pin(10,25,5);a.pin(22,25,5)
    a.rect(9,23,13,25,SHADOW);a.rect(21,23,25,25,SHADOW)
    return a


def cell():
    a=Art()
    a.rect(12,2,20,5,BRASS);a.rect(13,2,19,3,GOLD_LIGHT)
    a.rect(8,5,24,25,DARK);a.rect(10,4,22,27,DARK)
    a.rect(9,6,23,25,STEEL);a.rect(10,5,22,6,EDGE)
    a.rect(10,6,11,24,EDGE);a.rect(11,7,21,24,'#65866a')
    a.rect(11,7,13,22,'#afc99a');a.rect(13,7,20,9,'#88ac7c')
    a.rect(13,10,20,22,'#76996f')
    a.rect(11,14,21,18,'#345244');a.rect(13,15,20,17,'#cce0b9')
    a.rect(11,24,21,25,SHADOW);a.rect(12,25,20,26,STEEL)
    a.pin(12,27,4);a.pin(19,27,4)
    return a


NAMES=['Expansion Matrix','Range Extender','Speed Booster','Creative Speed Booster','Efficiency Upgrade']
NOTES=['Quatre banques mémoire, pistes de cuivre et petits contacts.','Ondes plus nettes, résonateur turquoise et pied métallique.','Vraies spires de cuivre dessinées autour d’un cœur cyan.','Boucle infinie continue, enchâssée comme la bobine normale.','Cellule mieux finie, verre vert et signe moins bien lisible.']
ARTS=[memory(),antenna(),coil(),infinity(),cell()]


def svg(a):
    pixels=''.join(f'<rect x="{x}" y="{y}" width="1" height="1" fill="{c}"/>' for y,row in enumerate(a.p) for x,c in enumerate(row) if c)
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges" role="img">'+pixels+'</svg>'


cards=[]
for i,(name,a,note) in enumerate(zip(NAMES,ARTS,NOTES)):
    drawing=svg(a)
    (OUT/f'upgrade-quality-{i}.svg').write_text(drawing,encoding='utf-8')
    cards.append(f'<article><div class="stage">{drawing}</div><h3>{name}</h3><p>{note}</p><div class="small"><span>Inventaire ×2</span>{drawing}</div></article>')

html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Composants 32×32</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:24px;margin:8px 0}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}p{font-size:13px;line-height:1.6;color:var(--muted-foreground,#666);max-width:760px}.grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px;margin:22px 0}.grid article{border:1px solid var(--border,#ddd);border-radius:8px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{height:176px;display:flex;align-items:center;justify-content:center;background:#14212b}.stage svg{width:144px;height:144px}svg{image-rendering:pixelated}h3{font-size:13px;margin:14px 12px 6px;min-height:32px}.grid p{font-size:12px;margin:0 12px;min-height:76px}.small{display:flex;justify-content:space-between;align-items:center;gap:8px;margin:12px}.small span{font-size:10px;color:var(--muted-foreground,#666)}.small svg{width:32px;height:32px;background:#14212b;flex-shrink:0}.note{padding:12px;border-left:3px solid var(--border,#ddd);font-size:12px}.strip{display:flex;gap:14px;flex-wrap:wrap}.strip span{font-size:12px;background:var(--secondary,#eee);color:var(--secondary-foreground,#333);padding:7px 10px;border-radius:5px}@media(max-width:850px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:500px){body{padding:14px}.grid{grid-template-columns:repeat(2,minmax(0,1fr))}.stage{height:152px}.stage svg{width:128px;height:128px}}
</style><body><div class="eyebrow">TEMPORAL / PISTE B · PASSE DE FINITION</div><h1>Les composants, en 32×32</h1><p>La même idée, <b>redessinée à une résolution native doublée</b> : bords plus précis, acier bleuté, cuivre et céramique mieux différenciés. Les détails viennent du pixel art, <b>pas de volumes 3D ajoutés</b>.</p><div class="strip"><span>32×32 natif</span><span>Sprites plats</span><span>Silhouettes conservées</span><span>Palette commune</span></div><div class="grid">CARDS</div><p class="note">APERÇU UNIQUEMENT — les cinq sprites ont été redessinés, pas simplement agrandis. Le reste de la direction validée ne change pas. Aucune ressource du mod remplacée, aucun build.</p></body></html>'''.replace('CARDS',''.join(cards))
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-upgrades-quality-05.html'
path.write_text(html,encoding='utf-8')
print(path)
print('Five original 32x32 sprites; preview only.')
