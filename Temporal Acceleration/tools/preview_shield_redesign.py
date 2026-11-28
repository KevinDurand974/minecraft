"""Static shield art study. Drafts only; no game resources or build.
32x32 flat module, low relief floor plaque and wall-facing placement preview.
"""
import base64
import json
import math
import os
import struct
import zlib
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
OUT.mkdir(exist_ok=True)
DARK='#243944'; METAL='#728e9c'; EDGE='#b4cdd0'; GOLD='#cfac70'; FACE='#3d5964'
CYAN='#76c8c5'; IVORY='#dce6d3'


def shield():
    p=[[None]*32 for _ in range(32)]
    polygon=[(16,1),(29,9),(29,13),(28,20),(25,25),(21,29),
             (16,31),(11,29),(7,25),(4,20),(3,13),(3,9)]
    def inside(x,y):
        hit=False
        for (ax,ay),(bx,by) in zip(polygon,polygon[1:]+polygon[:1]):
            if (ay>y)!=(by>y) and x<(bx-ax)*(y-ay)/(by-ay)+ax: hit=not hit
        return hit
    def distance(x,y):
        closest=100
        for (ax,ay),(bx,by) in zip(polygon,polygon[1:]+polygon[:1]):
            dx,dy=bx-ax,by-ay
            t=max(0,min(1,((x-ax)*dx+(y-ay)*dy)/(dx*dx+dy*dy)))
            closest=min(closest,math.hypot(x-ax-t*dx,y-ay-t*dy))
        return closest
    for y in range(32):
        for x in range(32):
            if not inside(min(x+.5,31.5-x),y+.5): continue
            d=distance(x+.5,y+.5)
            if d<.7: color=DARK
            elif d<1.5: color='#c7dbdc' if x<16 else METAL
            elif d<2.9: color='#8ca6ad' if x<16 else '#718d9b'
            elif d<3.5: color='#1d2e42'
            else: color='#385674' if x<16 else '#2d4561'
            p[y][x]=color
    # Integral steel crown, two shoulder studs, and a reinforced lower point.
    for y,x0,x1 in [(7,12,20),(8,13,19),(9,14,18)]:
        for x in range(x0,x1): p[y][x]=EDGE if y==7 else METAL
    for y in (5,6,7):
        for x in (15,16): p[y][x]=DARK
    for x0 in (5,25):
        p[11][x0]=EDGE;p[11][x0+1]=METAL
        p[12][x0]=METAL;p[12][x0+1]=DARK
    for y,x0,x1 in [(27,15,17),(28,14,18),(29,15,17)]:
        for x in range(x0,x1):
            if p[y][x]: p[y][x]=EDGE if y==27 else METAL
    # Small cyan inlays echo the angular ornamentation without importing the
    # reference's red bird or triangles: this remains a Temporal protection item.
    for x,y in [(9,21),(10,22),(11,23),(12,23)]:
        for X in (x,31-x):
            if p[y][X]:p[y][X]=CYAN
    # The crossed clock keeps the anti-acceleration identity. Clipped strike,
    # rather than a long diagonal that cuts through the shield silhouette.
    cx,cy=16,16
    for y in range(7,24):
        for x in range(7,25):
            dx,dy=x+.5-cx,y+.5-cy;r2=dx*dx+dy*dy
            if r2<=5.5**2:
                p[y][x]=GOLD if r2>4.5**2 else IVORY
                if r2<4.5**2 and ((abs(dx)<.7 and -4<dy<.5) or (-.5<dx<3.5 and abs(dy)<.7)): p[y][x]=DARK
                if r2<=4.9**2 and abs(dx+dy)<1.8: p[y][x]=DARK
                if r2<=4.9**2 and abs(dx+dy)<.7: p[y][x]=CYAN
    return p


def box(parts,a,b,c): parts.append({'from':a,'to':b,'color':c})


def plaque(image):
    p=[]
    box(p,[2,0,2],[14,.6,14],DARK)
    box(p,[2.5,.6,2.5],[13.5,1.2,13.5],METAL)
    box(p,[3,1.2,3],[13,1.4,13],DARK)
    # One solid, static shield in relief. No floating pieces, orbit, or motion.
    for y,row in enumerate(image):
        for x,color in enumerate(row):
            if not color: continue
            edge=any(not(0<=y+dy<32 and 0<=x+dx<32 and image[y+dy][x+dx]) for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)])
            top=2.65 if edge else 3.0
            box(p,[8+(x-16)*.43,1.4,8+(y-16)*.43],
                [8+(x+1-16)*.43,top,8+(y+1-16)*.43],color)
    return p


def wall(parts):
    result=[]
    for part in parts:
        if 'mesh' in part:
            result.append({'mesh':[[(x,16-z,y) for x,y,z in face] for face in part['mesh']], 'color':part['color']})
            continue
        corners=[(x,16-z,y) for x in (part['from'][0],part['to'][0])
                 for y in (part['from'][1],part['to'][1]) for z in (part['from'][2],part['to'][2])]
        result.append({'from':[min(c[i] for c in corners) for i in range(3)],
                       'to':[max(c[i] for c in corners) for i in range(3)],'color':part['color']})
    return result


def png_bytes(w,h,pixels):
    def chunk(k,d): return struct.pack('>I',len(d))+k+d+struct.pack('>I',zlib.crc32(k+d))
    rows=b''.join(b'\0'+pixels[y*w*4:(y+1)*w*4] for y in range(h))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(rows))+chunk(b'IEND',b'')


def render(parts,yaw=25,pitch=45):
    w,h=280,232
    sa,ca=math.sin(math.radians(yaw)),math.cos(math.radians(yaw))
    sp,cp=math.sin(math.radians(pitch)),math.cos(math.radians(pitch))
    def raw(v):
        x,y,z=[n-8 for n in v];d=sa*x+ca*z
        return ca*x-sa*z,-cp*y+sp*d,cp*d+sp*y
    allpoints=[]
    for p in parts:
        if 'mesh' in p: allpoints.extend(raw(v) for face in p['mesh'] for v in face)
        else: allpoints.extend(raw((x,y,z)) for x in (p['from'][0],p['to'][0]) for y in (p['from'][1],p['to'][1]) for z in (p['from'][2],p['to'][2]))
    xmin,xmax=min(p[0] for p in allpoints),max(p[0] for p in allpoints)
    ymin,ymax=min(p[1] for p in allpoints),max(p[1] for p in allpoints)
    scale=min(230/(xmax-xmin),190/(ymax-ymin))
    def project(v):
        x,y,d=raw(v);return w/2+(x-(xmin+xmax)/2)*scale,h/2+(y-(ymin+ymax)/2)*scale,d
    pixels=bytearray(w*h*4);depth=[-math.inf]*(w*h)
    def triangle(a,b,c,color):
        den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
        if abs(den)<1e-7:return
        for y in range(max(0,math.floor(min(a[1],b[1],c[1]))),min(h,math.ceil(max(a[1],b[1],c[1])))):
            for x in range(max(0,math.floor(min(a[0],b[0],c[0]))),min(w,math.ceil(max(a[0],b[0],c[0])))):
                aa=((b[1]-c[1])*(x+.5-c[0])+(c[0]-b[0])*(y+.5-c[1]))/den
                bb=((c[1]-a[1])*(x+.5-c[0])+(a[0]-c[0])*(y+.5-c[1]))/den;cc=1-aa-bb
                if min(aa,bb,cc)<-1e-6:continue
                d=aa*a[2]+bb*b[2]+cc*c[2];i=y*w+x
                if d<depth[i]-1e-7:continue
                depth[i]=d;pixels[i*4:i*4+4]=color
    for p in parts:
        if 'mesh' in p:
            for vertices in p['mesh']:
                a,b,c=vertices[:3]
                u=[b[i]-a[i] for i in range(3)];v=[c[i]-a[i] for i in range(3)]
                n=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]]
                length=math.sqrt(sum(t*t for t in n))
                if length<1e-7:continue
                n=[t/length for t in n]
                if sum(a*b for a,b in zip(n,(sa*cp,sp,ca*cp)))<=0:continue
                light=.65+.45*max(0,sum(a*b for a,b in zip(n,(-.35,.8,.45))))
                rgba=bytes([min(255,round(int(p['color'][i:i+2],16)*light)) for i in (1,3,5)]+[255])
                pts=[project(v) for v in vertices]
                for k in range(1,len(pts)-1):triangle(pts[0],pts[k],pts[k+1],rgba)
            continue
        x,y,z=p['from'];X,Y,Z=p['to']
        faces=[([(x,Y,Z),(x,y,Z),(X,y,Z),(X,Y,Z)],ca, .88),
               ([(X,Y,z),(X,y,z),(x,y,z),(x,Y,z)],-ca,.85),
               ([(X,Y,Z),(X,y,Z),(X,y,z),(X,Y,z)],sa,.72),
               ([(x,Y,z),(x,y,z),(x,y,Z),(x,Y,Z)],-sa,.8),
               ([(x,Y,z),(x,Y,Z),(X,Y,Z),(X,Y,z)],sp,1.08)]
        for vertices,visible,light in faces:
            if visible<=0:continue
            pts=[project(v) for v in vertices]
            rgba=bytes([min(255,round(int(p['color'][i:i+2],16)*light)) for i in (1,3,5)]+[255])
            for a,b,c in [(0,1,2),(0,2,3)]:triangle(pts[a],pts[b],pts[c],rgba)
    return png_bytes(w,h,pixels)


def sprite_svg(image):
    pixels=''.join(f'<rect x="{x}" y="{y}" width="1" height="1" fill="{c}"/>' for y,row in enumerate(image) for x,c in enumerate(row) if c)
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges" role="img">'+pixels+'</svg>'


image=shield();floor=plaque(image);mounted=wall(floor)
(OUT/'shield-module-12.svg').write_text(sprite_svg(image),encoding='utf-8')
(OUT/'shield-draft-12.json').write_text(json.dumps({'module':image,'floor':floor,'wall':mounted},indent=2),encoding='utf-8')
views=[]
for name,parts,yaw,pitch in [('floor',floor,25,50),('wall',mounted,25,18),('profile',floor,25,12)]:
    png=render(parts,yaw,pitch);(OUT/f'shield-{name}-12.png').write_bytes(png)
    views.append('<img alt="Aperçu du protecteur '+name+'" src="data:image/png;base64,'+base64.b64encode(png).decode()+'">')
module=sprite_svg(image)
reference=(OUT/'upgrade-polished-4.svg').read_text(encoding='utf-8')
creative=(OUT/'upgrade-polished-3.svg').read_text(encoding='utf-8')
html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Boucliers statiques</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:24px;margin:8px 0}h2{font-size:16px;margin:14px}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}p{font-size:13px;line-height:1.6;color:var(--muted-foreground,#666);max-width:800px}.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px;margin:22px 0}.card{border:1px solid var(--border,#ddd);border-radius:9px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{background:#14212b;height:232px;display:flex;align-items:center;justify-content:center}.stage img{max-width:100%;max-height:100%;image-rendering:pixelated}.stage svg{width:176px;height:176px;image-rendering:pixelated}.card p{margin:0 14px 16px;font-size:12px}.ref{display:flex;align-items:center;gap:14px;padding:10px 14px;background:var(--secondary,#eee);color:var(--secondary-foreground,#333);border-radius:7px;font-size:12px}.ref svg{width:48px;height:48px;flex-shrink:0;image-rendering:pixelated}.ref .guides{display:none}.bottom{display:grid;grid-template-columns:280px 1fr;gap:18px;align-items:center}.bottom .stage{height:180px;border-radius:8px}.note{font-size:12px;border-left:3px solid var(--border,#ddd);padding:12px}.badge{font-size:12px;display:inline-block;padding:6px 10px;border:1px solid var(--border,#ddd);border-radius:5px;margin-right:5px}@media(max-width:700px){body{padding:14px}.grid{grid-template-columns:1fr}.bottom{grid-template-columns:1fr}.stage{height:232px}}
</style><body><div class="eyebrow">TEMPORAL / PROTECTION · NOUVELLE PROPOSITION</div><h1>Une crête en acier, un cœur bleu</h1><p>Inspiré de ton image : <b>sommet en pointe, épaules larges, flancs resserrés et bordure d’acier épaisse</b>. Le fond devient bleu ardoise ; une petite crête et deux attaches renforcent son côté bouclier. L’horloge barrée, le laiton du cadran et les accents cyan conservent l’identité de Temporal.</p><span class="badge">Module : sprite plat 32×32</span><span class="badge">Bloc : relief statique</span><span class="badge">Hauteur totale : 3 / 16</span>
<div class="grid"><article class="card"><div class="stage">MODULE</div><h2>Module bouclier</h2><p>Silhouette à crête et bordure argentée biseautée, cadran barré au centre. Sprite plat 32×32, lisible en inventaire.</p></article><article class="card"><div class="stage">FLOOR</div><h2>Posé au sol</h2><p>Le bouclier occupe la face supérieure. Le socle reste mince ; seul le bouclier ressort légèrement.</p></article><article class="card"><div class="stage">WALL</div><h2>Posé sur un mur</h2><p>La même face devient verticale et regarde vers l’extérieur, donc vers nous lors de la pose. Aucun écran ni décor sur la tranche.</p></article></div>
<div class="ref">REFERENCE<span>Référence de palette : l’upgrade d’efficacité validé. Métal, accents en laiton et ombres sobres ; aucune modification des upgrades.</span></div>
<h2>Vérification de la faible épaisseur</h2><div class="bottom"><div class="stage">PROFILE</div><p>Socle : <b>1,4 pixel Minecraft</b>.<br>Bouclier : jusqu’à <b>3 pixels au total</b>, soit environ un cinquième d’un bloc.<br>Le relief est réel, mais tout reste fixé au support.</p></div>
<p class="note">PROPOSITION À VALIDER — rendus de travail, pas des captures en jeu. L’orientation à la pose et le remplacement de l’ancien rendu animé restent à implémenter après validation. Aucune ressource du mod remplacée, aucun build.</p></body></html>'''
for key,value in [('MODULE',module),('FLOOR',views[0]),('WALL',views[1]),('PROFILE',views[2]),('REFERENCE',reference),('CREATIVE',creative)]:html=html.replace(key,value)
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-shields-reference-12.html'
path.write_text(html,encoding='utf-8')
xs=[x for y,row in enumerate(image) for x,c in enumerate(row) if c];ys=[y for y,row in enumerate(image) for x,c in enumerate(row) if c]
assert min(xs)+max(xs)==31 and min(ys)+max(ys)==31
assert max(p['to'][1] for p in floor)==3.0
print(path)
print('Module centered; block height 3/16; three static views; no production mutations.')
