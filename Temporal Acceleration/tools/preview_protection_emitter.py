"""Low, static area-protection emitter. Approved hourglass module is untouched."""
import ast
import base64
import json
import math
import os
import struct
import zlib
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
DARK='#243944'; METAL='#728e9c'; EDGE='#b4cdd0'; GOLD='#cfac70'; CYAN='#76c8c5'
source=Path(__file__).with_name('preview_shield_redesign.py')
tree=ast.parse(source.read_text(encoding='utf-8'))
names={'box','wall','png_bytes','render','sprite_svg'}
exec(compile(ast.Module(body=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name in names],type_ignores=[]),str(source),'exec'),globals())
image=json.loads((OUT/'shield-emblems-13.json').read_text(encoding='utf-8'))['Sablier de stase']
p=[]
# Keep the approved upper layout. Replace only the vertical chassis walls
# with actual sloping faces, not a succession of little steps.
lower=[(2.5,.25),(13.5,.25),(15.75,2.5),(15.75,13.5),
       (13.5,15.75),(2.5,15.75),(.25,13.5),(.25,2.5)]
# Match the user's annotated image, not the previously assumed world-pixel
# dimensions. At these detail views (~12-14 screen px per model unit), the
# complete border (.16 bevel + .06 rim) stays under 3 screen px.
# Double the chassis height again relative to draft 22.
BEVEL_WIDTH=.16
BEVEL_HEIGHT=.24
RIM_WIDTH=.06
BASE_TOP=.416
def inset_profile(amount):
    near=.25+amount;far=16-near
    corner=2.75+amount*math.sqrt(2)-near
    return [(corner,near),(16-corner,near),(far,corner),(far,16-corner),
            (16-corner,far),(corner,far),(near,16-corner),(near,corner)]
upper=inset_profile(BEVEL_WIDTH)
assert math.isclose(upper[0][1]-lower[0][1],BEVEL_WIDTH)
assert math.isclose((sum(upper[0])-sum(lower[0]))/math.sqrt(2),BEVEL_WIDTH)
assert (BEVEL_WIDTH+RIM_WIDTH)*190/15.5 < 3
lo=[(x,0,z) for x,z in lower];hi=[(x,BEVEL_HEIGHT,z) for x,z in upper]
faces=[[lo[i],hi[i],hi[(i+1)%8],lo[(i+1)%8]] for i in range(8)]
faces.append(list(reversed(hi)))
p.append({'mesh':faces,'color':'#3a5361'})
def prism(profile,bottom,top,color):
    low=[(x,bottom,z) for x,z in profile];high=[(x,top,z) for x,z in profile]
    sides=[[low[i],high[i],high[(i+1)%8],low[(i+1)%8]] for i in range(8)]
    p.append({'mesh':sides+[list(reversed(high))],'color':color})
# Match the band to the new top footprint: no overhang beyond the bevel.
prism(upper,BEVEL_HEIGHT,.4,METAL)
prism(inset_profile(BEVEL_WIDTH+RIM_WIDTH),.4,BASE_TOP,'#3a5361')
# Four solid radial arms. The cyan windows represent field diffusion, not
# fuel slots, energy connectors or any proposed new gameplay mechanic.
for quarter in range(4):
    def radial(a,b,color):
        points=[]
        for x in (a[0],b[0]):
            for y in (a[1],b[1]):
                for z in (a[2],b[2]):
                    X,Z=x,z
                    for _ in range(quarter):X,Z=16-Z,X
                    points.append((X,y,Z))
        box(p,[min(v[i] for v in points) for i in range(3)],[max(v[i] for v in points) for i in range(3)],color)
    # A shallow integrated housing gives each relay a machine-like shape.
    # Small flush brass end tabs replace the original tall projecting caps.
    radial([5.75,2.54,1.5],[10.25,2.8,3],DARK)
    radial([6.25,2.8,1.7],[9.75,2.85,2.8],CYAN)
    radial([5.75,2.8,1.5],[6.25,2.86,3],GOLD)
    radial([9.75,2.8,1.5],[10.25,2.86,3],GOLD)
# A socket firmly mounts the shield to the middle of the chassis.
box(p,[5,2.54,4],[11,2.8,12],DARK)
for y,row in enumerate(image):
    for x,color in enumerate(row):
        if not color:continue
        boundary=any(not(0<=y+dy<32 and 0<=x+dx<32 and image[y+dy][x+dx]) for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)])
        top=2.8 + (.85 if boundary else 1.2) * .5
        box(p,[8+(x-16)*.31,2.8,8+(y-16)*.31],
            [8+(x+1-16)*.31,top,8+(y+1-16)*.31],color)
# Lower the mounted components together onto the thin chassis. Do not
# flatten the approved shield, relay housings or their small brass end tabs.
for part in p:
    if 'mesh' not in part:
        part['from'][1]-=2.54-BASE_TOP
        part['to'][1]-=2.54-BASE_TOP
assert math.isclose(max(part['to'][1] for part in p if 'to' in part),.86+BASE_TOP)
assert all(0<=n<=16 for part in p for v in
           ([v for face in part['mesh'] for v in face] if 'mesh' in part else [part['from'],part['to']]) for n in v)
(OUT/'protection-emitter-25.json').write_text(json.dumps({'floor':p,'wall':wall(p),'module':image},indent=2),encoding='utf-8')
views=[]
for name,parts,yaw,pitch in [('floor',p,25,50),('wall',wall(p),25,18),('top',p,0,90),('profile',p,25,12)]:
    png=render(parts,yaw,pitch);(OUT/f'protection-emitter-25-{name}.png').write_bytes(png)
    views.append('<img alt="Émetteur de protection, vue '+name+'" src="data:image/png;base64,'+base64.b64encode(png).decode()+'">')
module=sprite_svg(image)
html='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Émetteur de stase</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}h1{font-size:25px;margin:10px 0}h2{font-size:16px;margin:15px}p{font-size:13px;line-height:1.65;color:var(--muted-foreground,#666)}.intro{max-width:800px}.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px;margin:20px 0}.card{background:var(--card,#fff);color:var(--card-foreground,#171717);border:1px solid var(--border,#ddd);border-radius:9px;overflow:hidden}.stage{display:flex;align-items:center;justify-content:center;background:#14212b;height:246px}.stage img{width:280px;max-width:100%;image-rendering:pixelated}.card p{margin:0 15px 16px}.details{display:grid;grid-template-columns:1fr 1fr;gap:16px}.details .stage{height:200px}.confirmed{display:flex;align-items:center;gap:18px;border:1px solid var(--border,#ddd);border-radius:8px;padding:14px;margin-top:22px}.confirmed svg{width:80px;height:80px;image-rendering:pixelated;flex-shrink:0;background:#14212b;border-radius:4px}.confirmed p{margin:0}.pill{display:inline-block;padding:6px 10px;margin-right:6px;font-size:11px;border:1px solid var(--border,#ddd);border-radius:5px}.note{border-left:3px solid var(--border,#ddd);padding:12px;margin-top:18px;font-size:12px}@media(max-width:640px){body{padding:14px}.grid,.details{grid-template-columns:1fr}}
</style><body><div class="eyebrow">TEMPORAL / BLOC PROTECTEUR · NOUVELLE DIRECTION</div><h1>Bouclier plus bas, base conservée</h1><p class="intro">Le <b>relief du bouclier est réduit de moitié</b>, sans modifier son dessin ni sa largeur. La base conserve exactement la hauteur et la bordure validées ; les quatre relais restent inchangés. Le module de protection n’est pas modifié.</p><span class="pill">Bordure : ≤ 3 px sur l’aperçu</span><span class="pill">Aucune animation</span><span class="pill">Bouclier conservé</span>
<div class="grid"><article class="card"><div class="stage">FLOORVIEW</div><h2>Au sol · diffuseur de zone</h2><p>Face principale vers le haut. Les relais ont de nouveau leur petit support et leurs embouts en laiton, mais leur relief est réduit. Le bouclier reste dominant.</p></article><article class="card"><div class="stage">WALLVIEW</div><h2>Au mur · même machine orientée vers nous</h2><p>Le boîtier reste mince et le bouclier ressort de sa face avant. Même vocabulaire acier, laiton et cyan que les composants.</p></article></div>
<div class="details"><article class="card"><div class="stage">TOPVIEW</div><h2>Lecture de dessus</h2><p>Repère jaune : seulement un fin liseré au bord, 3 px maximum à cette échelle. Le large pourtour incliné est supprimé.</p></article><article class="card"><div class="stage">PROFILEVIEW</div><h2>Profil bas</h2><p>La base garde sa dernière hauteur validée. Seule l’épaisseur du bouclier au-dessus de son support est divisée par deux.</p></article></div>
<div class="confirmed">MODULESVG<p><b>Module validé : inchangé.</b><br>Le sablier, la forme du bouclier, ses couleurs et ses détails restent ceux de la proposition choisie.</p></div>
<p class="note">PROPOSITION VISUELLE UNIQUEMENT — pas de nouvelle mécanique, pas de consommation RF ajoutée, pas de particules ou de champ animé proposés. Aucune ressource du jeu remplacée, aucun build. L’orientation reste à intégrer après validation.</p></body></html>'''
for token,value in [('FLOORVIEW',views[0]),('WALLVIEW',views[1]),('TOPVIEW',views[2]),('PROFILEVIEW',views[3]),('MODULESVG',module)]:html=html.replace(token,value)
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-protection-emitter-25.html'
path.write_text(html,encoding='utf-8')
print(path)
print('Shield relief halved; approved chassis and relays unchanged; preview only.')
