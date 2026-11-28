"""Standalone art proposal. Writes ONLY draft meshes and a self-contained Orca visual.
No imports from the production resource generator, no game resources, no build.
Cuboids use Minecraft model units; the board is a concept renderer, not a game capture.
"""
import base64
import struct
import zlib
import json
import math
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parent
OUT = ROOT / '.machine-design-preview'
OUT.mkdir(exist_ok=True)
STEEL, EDGE, DARK, BRASS, GOLD = '#526c7b', '#91afbb', '#172630', '#b78b50', '#e3bd79'
CYAN, ICE, ORANGE = '#48c5d4', '#bcf2ed', '#ed9946'
models = []


def box(parts, a, b, color):
    parts.append({'from': a, 'to': b, 'color': color})


def b(parts, x, y, z, w, h, d, color):
    box(parts, [x, y, z], [x+w, y+h, z+d], color)


def badge(parts, x, y, z, size=8, accent=CYAN):
    # Stepped octagonal compass casing, not a rectangular circuit card.
    s = size / 8
    def q(a, c, w, h, d, color, dz=0):
        b(parts, x+a*s, y+c*s, z+dz*s, w*s, h*s, d*s, color)
    q(1, 0, 6, 8, 1.5, BRASS)
    q(0, 1, 8, 6, 1.5, BRASS)
    q(1, 1, 6, 6, .4, DARK, 1.5)
    q(2, 2, 4, 4, .25, accent, 1.9)
    q(3, 3, 2, 2, .15, DARK, 2.15)
    for a, c in [(3.5, 1), (3.5, 6), (1, 3.5), (6, 3.5)]:
        q(a, c, 1, 1, .2, ICE, 2)


p = []
b(p, 6, 1, 6.5, 4, 4, 2, STEEL)
b(p, 7, 0, 7, 2, 1, 1.2, GOLD)
badge(p, 3, 4, 7, 10)
b(p, 7, 14, 7, 2, 1.5, 1.5, STEEL)
models.append(('target_link', 'Target Link', 'Un sceau-boussole en laiton, à cœur cyan.', p))

p = []
b(p, 6, 1, 6.5, 4, 5, 2, STEEL)
b(p, 7, 0, 7, 2, 1, 1, GOLD)
b(p, 3, 6, 6.5, 10, 2, 2, BRASS)
b(p, 3, 7, 6.5, 1.5, 3, 1.5, STEEL)
b(p, 11.5, 7, 6.5, 1.5, 3, 1.5, STEEL)
badge(p, 1, 9, 7, 6, CYAN)
badge(p, 9, 9, 7, 6, '#86aee0')
b(p, 7, 4, 8.5, 2, 1, .3, CYAN)
models.append(('advanced_target_link', 'Advanced Target Link', 'Deux têtes reliées : les deux coins de la zone.', p))

p = []
b(p, 1, 0, 1, 14, 2, 14, DARK)
b(p, 1, 2, 1, 14, 1, 14, BRASS)
b(p, 2, 3, 2, 12, 9, 12, STEEL)
b(p, 3, 12, 3, 10, 1, 10, EDGE)
b(p, 4, 13, 4, 8, .4, 8, DARK)
# Single broad front instrument rather than many little LEDs.
b(p, 3, 5, 14, 10, 6, .5, BRASS)
b(p, 4, 6, 14.5, 8, 4, .15, DARK)
b(p, 5, 7, 14.7, 6, 2, .1, CYAN)
b(p, 7, 6, 14.8, 2, 4, .1, CYAN)
b(p, 7, 7, 14.95, 2, 2, .05, DARK)
b(p, 7.5, 7.5, 15.01, 1, 1, .05, ICE)
for x in [4, 10]: b(p, x, 3.6, 14, 2, .7, .5, GOLD)
# Clean, inset side panels; restrained top induction plate.
b(p, 14, 5, 4, .2, 5, 8, DARK)
for z in [5, 8, 11]: b(p, 14.2, 6, z, .1, 3, .6, STEEL)
b(p, 6, 13.4, 6, 4, .15, 4, BRASS)
b(p, 7, 13.55, 7, 2, .1, 2, CYAN)
models.append(('temporal_controller', 'Temporal Controller', 'Une console basse, un seul instrument central.', p))

p = []
b(p, 1, 0, 1, 14, 2, 14, DARK)
b(p, 2, 2, 2, 12, 11, 12, STEEL)
b(p, 1, 3, 1, 14, 10, 14, STEEL)
b(p, 2, 13, 2, 12, 1, 12, EDGE)
b(p, 3, 14, 3, 10, .5, 10, DARK)
b(p, 4, 14.5, 4, 8, .3, 8, STEEL)
# Warm furnace door, clearly distinct from the controller's cool instrument.
b(p, 3, 3, 15, 10, 9, .45, BRASS)
b(p, 4, 4, 15.45, 8, 7, .15, DARK)
b(p, 5, 4, 15.61, 6, 3, .05, '#b55c30')
for x, height in [(5, 3), (7, 5), (9, 4)]:
    b(p, x, 4, 15.67, 1.5, height, .05, ORANGE)
    b(p, x+.4, 4, 15.73, .6, height-1, .05, '#f5ca6a')
for y in [5, 8]: b(p, 4, y, 15.8, 8, .65, .3, STEEL)
b(p, 12, 6.2, 15.8, 1, 2.6, .5, GOLD)
b(p, 14.95, 4, 4, .2, 7, 8, DARK)
for y in [5, 7, 9]: b(p, 15.15, y, 5, .15, .6, 6, EDGE)
models.append(('fuel_generator', 'Fuel Generator', 'Un petit four industriel : porte chaude et flanc refroidi.', p))


def cartridge(kind, name, accent, note):
    p = []
    # Physical plug-in cartridge: an open metal cradle, central ceramic core,
    # and three gold contacts. Every function has relief, not a printed label.
    b(p, 4.5, 4, 7, 7, 8, 1.5, DARK)
    for x in [3.5, 11.5]: b(p, x, 3, 6.5, 1, 10, 2.5, STEEL)
    b(p, 4.5, 12, 6.5, 7, 1, 2.5, BRASS)
    b(p, 4.5, 3, 6.5, 7, 1, 2.5, BRASS)
    for x in [5, 7.5, 10]: b(p, x, 1, 7, 1, 2, 1.5, GOLD)
    if kind == 'expansion_matrix':
        for x, y in [(5, 5), (8.5, 5), (5, 8.5), (8.5, 8.5)]:
            b(p, x, y, 8.5, 2.5, 2.5, 1, accent)
            b(p, x+.5, y+.5, 9.5, 1.5, 1.5, .1, ICE)
    elif kind == 'range_extender':
        b(p, 7.3, 5, 8.5, 1.4, 6.2, 1, accent)
        for x in [5, 10]: b(p, x, 7, 8.5, 1, 3, 1, accent)
        b(p, 5, 6, 8.5, 6, 1.2, 1, BRASS)
    elif kind == 'speed_booster':
        for base in [5, 8.3]:
            for dx, dy in [(0, 0), (1, 1), (2, 2), (1, 3), (0, 4)]:
                b(p, base+dx*.8, 5.2+dy, 8.5, 1.4, 1.4, 1, accent)
    elif kind == 'creative_speed_booster':
        for x, y in [(5, 6), (5, 9), (6, 5), (6, 10), (7, 6), (7, 9), (8, 7), (8, 8), (9, 6), (9, 9), (10, 5), (10, 10), (11, 6), (11, 9)]:
            b(p, x-.5, y, 8.5, 1, 1, 1, accent)
    else:
        b(p, 5.3, 5, 8.5, 5.4, 6, 1, accent)
        b(p, 6.2, 6, 9.5, 3.6, 4, .15, DARK)
        b(p, 7, 11, 8.5, 2, 1, 1, BRASS)
        b(p, 6.8, 7.7, 9.65, 2.4, .7, .1, ICE)
    models.append((kind, name, note, p))


cartridge('expansion_matrix', 'Expansion Matrix', '#d9bb6b', 'Quatre cellules de mémoire en relief.')
cartridge('range_extender', 'Range Extender', '#68c4b9', 'Un petit résonateur à trois branches.')
cartridge('speed_booster', 'Speed Booster', '#e3a15d', 'Deux chevrons mécaniques saillants.')
cartridge('creative_speed_booster', 'Creative Speed Booster', '#bd9fe9', 'Le même châssis, un cœur infini violet.')
cartridge('efficiency_upgrade', 'Efficiency Upgrade', '#9fc8a1', 'Une cellule d’énergie avec le signe moins.')

from machine_design_v2 import revise
models = revise(models)

# Export drafts in an intentionally non-packaged directory.
(OUT / 'meshes.json').write_text(json.dumps(models, indent=2), encoding='utf-8')


def shade(color, light):
    rgb = [int(color[i:i+2], 16) for i in (1, 3, 5)]
    return '#'+''.join(f'{min(255, round(v*light)):02x}' for v in rgb)


def svg(parts, yaw=25):
    a, pitch = math.radians(yaw), math.radians(24)
    sa, ca, sp, cp = math.sin(a), math.cos(a), math.sin(pitch), math.cos(pitch)
    def project(v):
        x, y, z = [n-8 for n in v]
        d = sa*x+ca*z
        return [120+(ca*x-sa*z)*8.4, 100+(-cp*y+sp*d)*8.4, cp*d+sp*y]
    triangles = []
    for part in parts:
        x, y, z = part['from']; X, Y, Z = part['to']
        faces = [([(x,Y,Z),(x,y,Z),(X,y,Z),(X,Y,Z)], ca, 1),
                 ([(X,Y,z),(X,y,z),(x,y,z),(x,Y,z)], -ca, .72),
                 ([(X,Y,Z),(X,y,Z),(X,y,z),(X,Y,z)], sa, .72),
                 ([(x,Y,z),(x,y,z),(x,y,Z),(x,Y,Z)], -sa, .86),
                 ([(x,Y,z),(x,Y,Z),(X,Y,Z),(X,Y,z)], sp, 1.18)]
        for face_index, (vertices, visible, lighting) in enumerate(faces):
            if part.get('only_face') and part['only_face'] != ('south', 'north', 'east', 'west', 'up')[face_index]: continue
            if visible <= 0: continue
            pts = [project(v) for v in vertices]
            color = shade(part['color'], lighting)
            for indices in [(0, 1, 2), (0, 2, 3)]: triangles.append(([pts[i] for i in indices], color))
    width, height = 240, 196
    pixels = bytearray(width*height*4)
    depth = [-math.inf]*(width*height)
    for (a, b, c), color in triangles:
        denom = (b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
        if abs(denom) < .00001: continue
        rgba = bytes([int(color[i:i+2], 16) for i in (1, 3, 5)]+[255])
        for y in range(max(0, math.floor(min(v[1] for v in (a,b,c)))), min(height, math.ceil(max(v[1] for v in (a,b,c))))):
            for x in range(max(0, math.floor(min(v[0] for v in (a,b,c)))), min(width, math.ceil(max(v[0] for v in (a,b,c))))):
                aa = ((b[1]-c[1])*(x+.5-c[0])+(c[0]-b[0])*(y+.5-c[1]))/denom
                bb = ((c[1]-a[1])*(x+.5-c[0])+(a[0]-c[0])*(y+.5-c[1]))/denom
                cc = 1-aa-bb
                if min(aa,bb,cc) < -.000001: continue
                z = aa*a[2]+bb*b[2]+cc*c[2]; index = y*width+x
                if z < depth[index]: continue
                depth[index] = z; pixels[index*4:index*4+4] = rgba
    def chunk(kind, data):
        return struct.pack('>I', len(data))+kind+data+struct.pack('>I', zlib.crc32(kind+data))
    rows = b''.join(b'\0'+pixels[y*width*4:(y+1)*width*4] for y in range(height))
    png = b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR', struct.pack('>IIBBBBB',width,height,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(rows))+chunk(b'IEND',b'')
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 196" role="img"><image width="240" height="196" href="data:image/png;base64,'+base64.b64encode(png).decode()+'"/></svg>'

for key, name, note, parts in models:
    image = svg(parts)
    (OUT / (key+'.svg')).write_text(image, encoding='utf-8')
    (OUT / (key+'.png')).write_bytes(base64.b64decode(image.split('base64,')[1].split('"')[0]))

ui = '''<svg viewBox="-4 -4 260 228" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Maquette de la nouvelle interface Fuel Generator">
<rect x="4" y="5" width="248" height="216" fill="#000" opacity=".4"/>
<rect x="-2" y="-2" width="252" height="220" fill="#e7bb61" opacity=".215"/>
<rect x="-1" y="-1" width="250" height="218" fill="#090e15"/>
<rect width="248" height="216" fill="#e7bb61" opacity=".47"/>
<rect x="1" y="1" width="246" height="214" fill="#111923"/>
<rect x="1" y="1" width="246" height="27" fill="#1a2532"/>
<path d="M12 28.5H236" stroke="#e7bb61" stroke-opacity=".39"/>
<path d="M0 1H10 M238 1H248 M0 215H10 M238 215H248 M1 0V9 M247 0V9 M1 207V216 M247 207V216" stroke="#e7bb61" stroke-width="2"/><path d="M8 8H12V19H8ZM13 11H17V19H13Z" fill="#eda34e"/>
<g fill="#e1e9e6" font-family="monospace" font-size="9"><text x="24" y="17">FUEL GENERATOR</text></g><text x="237" y="17" text-anchor="end" fill="#d9ba7d" font-family="monospace" font-size="8">80 RF/t</text>
<rect x="9" y="35" width="78" height="77" fill="#192732"/><rect x="96" y="35" width="143" height="77" fill="#192732"/>

<rect x="35" y="53" width="26" height="26" fill="#71828a"/><rect x="36" y="54" width="24" height="24" fill="#0e1920"/>
<path d="M43 58H52V60H55V67H53V71H43V69H40V63H43Z" fill="#30363a"/><path d="M43 60H50V62H53V66H50V68H43Z" fill="#51565a"/><path d="M44 60H49V62H44Z" fill="#70797b"/>
<path d="M46 82H49V86H51V90H45V87H46Z" fill="#f0a247"/><path d="M47 86H49V90H47Z" fill="#f5d376"/>
<rect x="19" y="95" width="58" height="4" fill="#0c1820"/><rect x="19" y="95" width="37" height="4" fill="#daa25b"/>
<text x="48" y="107" text-anchor="middle" font-family="monospace" font-size="6" fill="#a1adb1">Combustion · 64 %</text>
<text x="108" y="65" font-family="monospace" font-size="12" fill="#ddf3e9">65 000 <tspan font-size="7" fill="#91a6b0">RF</tspan></text>
<rect x="108" y="75" width="119" height="9" fill="#0a171c"/><rect x="109" y="76" width="76" height="7" fill="#68c9a5"/><rect x="109" y="76" width="76" height="1" fill="#b7ead4"/>
<text x="226" y="93" text-anchor="end" font-family="monospace" font-size="6" fill="#91a6b0">/ 100 000 RF</text>
<rect x="109" y="101" width="3" height="3" fill="#f0a247"/><text x="117" y="105" font-family="monospace" font-size="7" fill="#dbbc83">En production</text>
<text x="43" y="125" font-family="monospace" font-size="8" fill="#b2c1c7">Inventaire</text>
'''
for row in range(4):
    for col in range(9):
        x, y = 43+col*18, 131+row*18+(5 if row == 3 else 0)
        ui += f'<rect x="{x}" y="{y}" width="17" height="17" fill="#61737e"/><rect x="{x+1}" y="{y+1}" width="16" height="16" fill="#12202a"/>'
ui += '</svg>'
(OUT / 'generator-ui.svg').write_text(ui, encoding='utf-8')

cards = []
for i, (key, name, note, parts) in enumerate(models):
    cards.append(f'<article class="card"><div class="scene" data-model="{i}">{svg(parts)}</div><h3>{name}</h3><p>{note}</p></article>')

html = '''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Temporal · Upgrades plats</title><style>
*{box-sizing:border-box}body{margin:0;padding:24px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}h1{font-size:24px;margin:8px 0}h2{font-size:18px;margin:28px 0 12px}p{color:var(--muted-foreground,#666);line-height:1.5;font-size:13px}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}.lead{max-width:760px}button{background:var(--secondary,#eee);color:var(--secondary-foreground,#171717);border:1px solid var(--border,#ddd);padding:7px 12px;border-radius:6px;cursor:pointer}button:hover{background:var(--accent,#ddd);color:var(--accent-foreground,#111)}.toolbar{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin:16px 0}.toolbar label{font-size:12px}.toolbar input{width:120px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:12px}.card{border:1px solid var(--border,#ddd);border-radius:9px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.card h3{font-size:14px;margin:13px 14px 4px}.card p{margin:0 14px 16px;font-size:12px}.scene{background:radial-gradient(ellipse at 50% 60%,#243743,#111c25 75%);height:196px}.scene svg,.scene canvas{width:100%;height:100%;object-fit:contain;image-rendering:pixelated}.swatches{display:flex;gap:12px;flex-wrap:wrap;font-size:11px;margin:16px 0}.swatches span{display:flex;gap:6px;align-items:center}.swatches i{display:inline-block;width:12px;height:12px;border-radius:2px}.uirow{display:grid;grid-template-columns:minmax(280px,520px) minmax(180px,1fr);gap:24px;align-items:center}.mockup{background:#101922;padding:14px;border-radius:8px}.mockup svg{width:100%;display:block;image-rendering:pixelated}.uirow li{font-size:13px;line-height:1.6;margin:10px 0}.note{padding:12px;border-left:3px solid var(--border,#ddd);font-size:12px;color:var(--muted-foreground,#666)}@media(max-width:620px){body{padding:14px}.uirow{grid-template-columns:1fr}.grid{grid-template-columns:repeat(2,minmax(0,1fr))}.scene{height:158px}}
</style><body><div class="eyebrow">TEMPORAL / ÉTUDE VISUELLE 03</div><h1>Plus plat. Plus Minecraft.</h1>
<p class="lead"><b>Des objets fins et des blocs cubiques à textures pixel art.</b> Le Controller reprend le langage de circuits du ME Controller d’Applied Energistics, avec un motif cyan original. Le générateur revient au four classique. L’UI conserve son agencement validé et retrouve le fond et les coins des autres écrans.</p>
<div class="swatches"><span><i style="background:#526c7b"></i>Acier</span><span><i style="background:#b78b50"></i>Laiton</span><span><i style="background:#48c5d4"></i>Temporel</span><span><i style="background:#ed9946"></i>Chaleur</span></div>
<div class="toolbar"><button id="front">Face</button><button id="quarter">Trois-quarts</button><button id="turn">Tourner</button><label>Angle <input id="yaw" type="range" min="-180" max="180" value="25"></label></div>
<h2>Target Links — des sceaux presque plats</h2><div class="grid">CARDS_LINKS</div>
<h2>Machines — un cube, des textures, aucun relief décoratif</h2><div class="grid">CARDS_BLOCKS</div>
<h2>Upgrades — plats, comme les Links</h2><p>Sprites pixel art : un seul plan pour la carte et son symbole, sans cadre saillant ni pièces en relief. Même construction que les Links ; motifs, couleurs et contacts conservés. Tout le reste est inchangé.</p><div class="grid">CARDS_UPGRADES</div>
<h2>Fuel Generator — nouvelle interface</h2><div class="uirow"><div class="mockup">UI_SVG</div><div><ul><li><b>Agencement conservé</b> : slot et flamme à gauche, jauge et valeurs à droite.</li><li>Titres « Combustible » et « Énergie » supprimés : les éléments parlent d’eux-mêmes.</li><li><b>Fond #111923, bandeau #1A2532, ombre et coins en équerre</b> repris du composant commun aux autres UI.</li><li>Aucun changement de fonctionnement ni de consommation.</li></ul></div></div>
<p class="note">PROPOSITION À VALIDER — sprites fins, blocs à textures pixel art originales et maquette d’interface. Références : ME Controller d’Applied Energistics et four vanilla, sans reprise de leurs textures. Ce n’est pas une capture en jeu : pixel textures finales, éclairage et police Minecraft restent à intégrer. Clock, wrench, modules d’accélération et boucliers restent inchangés. Aucune ressource du mod remplacée, aucun build.</p>
<script>const models=MODELS_JSON;
function shade(c,f){return '#'+[1,3,5].map(i=>Math.min(255,Math.round(parseInt(c.slice(i,i+2),16)*f)).toString(16).padStart(2,'0')).join('')}
function render(parts,angle){const a=angle*Math.PI/180,sa=Math.sin(a),ca=Math.cos(a),sp=Math.sin(24*Math.PI/180),cp=Math.cos(24*Math.PI/180),canvas=document.createElement('canvas');canvas.width=240;canvas.height=196;const ctx=canvas.getContext('2d'),image=ctx.createImageData(240,196),depth=new Float32Array(240*196).fill(-Infinity);
function triangle(a,b,c,color){const den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1]);if(Math.abs(den)<.00001)return;
for(let y=Math.max(0,Math.floor(Math.min(a[1],b[1],c[1])));y<Math.min(196,Math.ceil(Math.max(a[1],b[1],c[1])));y++)for(let x=Math.max(0,Math.floor(Math.min(a[0],b[0],c[0])));x<Math.min(240,Math.ceil(Math.max(a[0],b[0],c[0])));x++){const aa=((b[1]-c[1])*(x+.5-c[0])+(c[0]-b[0])*(y+.5-c[1]))/den,bb=((c[1]-a[1])*(x+.5-c[0])+(a[0]-c[0])*(y+.5-c[1]))/den,cc=1-aa-bb;if(Math.min(aa,bb,cc)<-.000001)continue;const z=aa*a[2]+bb*b[2]+cc*c[2],i=y*240+x;if(z<depth[i])continue;depth[i]=z;image.data.set(color,i*4)}}
function project(v){const [x,y,z]=v.map(n=>n-8),d=sa*x+ca*z;return [120+(ca*x-sa*z)*8.4,100+(-cp*y+sp*d)*8.4,cp*d+sp*y]}
for(const part of parts){const [x,y,z]=part.from,[X,Y,Z]=part.to;const faces=[[[[x,Y,Z],[x,y,Z],[X,y,Z],[X,Y,Z]],ca,1],[[[X,Y,z],[X,y,z],[x,y,z],[x,Y,z]],-ca,.72],[[[X,Y,Z],[X,y,Z],[X,y,z],[X,Y,z]],sa,.72],[[[x,Y,z],[x,y,z],[x,y,Z],[x,Y,Z]],-sa,.86],[[[x,Y,z],[x,Y,Z],[X,Y,Z],[X,Y,z]],sp,1.18]];
for(const [faceIndex,[vertices,visible,light]] of faces.entries()){if(part.only_face&&part.only_face!==['south','north','east','west','up'][faceIndex])continue;if(visible<=0)continue;const points=vertices.map(project),hex=shade(part.color,light),color=[1,3,5].map(i=>parseInt(hex.slice(i,i+2),16));color.push(255);triangle(points[0],points[1],points[2],color);triangle(points[0],points[2],points[3],color)}}
ctx.putImageData(image,0,0);return canvas}
const slider=document.querySelector('#yaw');let playing=false,last=0,angle=25;
function draw(){document.querySelectorAll('[data-model]').forEach(el=>el.replaceChildren(render(models[+el.dataset.model][3],angle)))}
slider.oninput=()=>{angle=+slider.value;draw()};document.querySelector('#front').onclick=()=>{angle=0;slider.value=angle;draw()};document.querySelector('#quarter').onclick=()=>{angle=25;slider.value=angle;draw()};
document.querySelector('#turn').onclick=()=>{playing=!playing;document.querySelector('#turn').textContent=playing?'Pause':'Tourner'};
function frame(t){if(playing){angle=(angle+Math.min(100,t-last)*.025+180)%360-180;slider.value=angle;draw()}last=t;requestAnimationFrame(frame)}requestAnimationFrame(frame);
</script></body></html>'''
html = html.replace('CARDS_LINKS', ''.join(cards[:2])).replace('CARDS_BLOCKS', ''.join(cards[2:4])).replace('CARDS_UPGRADES', ''.join(cards[4:])).replace('UI_SVG', ui).replace('MODELS_JSON', json.dumps(models, ensure_ascii=False))
folder = Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])
path = folder / 'temporal-atelier-preview-03.html'
path.write_text(html, encoding='utf-8')
print(path)
print(f'{len(models)} draft meshes; {len(html.encode())} bytes; production resources untouched')
