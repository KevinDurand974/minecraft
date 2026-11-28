"""Consolidated board of approved art drafts. Does not regenerate designs."""
import ast
import base64
import html
import json
import math
import os
import struct
import zlib
from pathlib import Path

OUT=Path(__file__).resolve().parent/'.machine-design-preview'
# Use the original flat-link renderer without executing its generation code.
source=Path(__file__).with_name('preview_machine_redesign.py')
tree=ast.parse(source.read_text(encoding='utf-8'))
exec(compile(ast.Module(body=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name in {'shade','svg'}],type_ignores=[]),str(source),'exec'),globals())
models=json.loads((OUT/'meshes.json').read_text(encoding='utf-8'))
by_name={key:parts for key,name,note,parts in models}


def png(name,label):
    raw=(OUT/name).read_bytes()
    return '<img alt="'+html.escape(label,quote=True)+'" src="data:image/png;base64,'+base64.b64encode(raw).decode()+'">'


def vector(name):return (OUT/name).read_text(encoding='utf-8')


def card(title,image,note,kind='',tag=''):
    badge=f'<span class="tag">{html.escape(tag)}</span>' if tag else ''
    return f'<article class="card {kind}"><div class="stage">{image}</div><div class="caption"><h3>{html.escape(title)}</h3>{badge}<p>{html.escape(note)}</p></div></article>'


links=''.join(card(title,svg(by_name[key],yaw=0),note,'link') for key,title,note in [
    ('target_link','Target Link','Sceau plat pour lier une cible.'),
    ('advanced_target_link','Advanced Target Link','Deux repères pour définir les coins d’une zone.')])
machines=''.join([
    card('Temporal Controller',png('temporal_controller.png','Temporal Controller'),'Cube à circuits cyan, relief décoratif minimal.'),
    card('Fuel Generator',png('fuel_generator.png','Fuel Generator'),'Four classique en acier, foyer orange et textures sobres.')])
upgrades=''.join(card(title,vector(f'upgrade-polished-{i}.svg'),note,'upgrade') for i,(title,note) in enumerate([
    ('Expansion Matrix','Grille de cellules · laiton et acier.'),
    ('Range Extender','Résonateur à trois branches · cyan.'),
    ('Speed Booster','Deux chevrons nets · cuivre orangé.'),
    ('Creative Speed Booster','Infini violet aligné ; pieds raccourcis de 1 px.'),
    ('Efficiency Upgrade','Cellule verte au signe moins.')]))
module=vector('shield-emblem-13-0.svg')
protection=''.join([
    card('Module de protection',module,'Bouclier à crête, bordure acier et sablier de stase.','shield','Validé'),
    card('Protecteur · au sol',png('protection-emitter-25-floor.png','Protecteur posé au sol'),'Base validée conservée ; relief du bouclier divisé par deux. Relais et bordure inchangés.','protector','Statique'),
    card('Protecteur · au mur',png('protection-emitter-25-wall.png','Protecteur posé au mur'),'La face principale regarde vers nous ; même forme, sans animation.','protector')])
profile=png('protection-emitter-25-profile.png','Profil de la dernière base validée')
ui=vector('generator-ui.svg')
unchanged_names=json.loads((OUT/'unchanged-items-26.json').read_text(encoding='utf-8'))
labels={'clock_ticker':'Clock Ticker','creative_clock_ticker':'Creative Clock Ticker',
        'wrench':'Wrench','creative_accelerator':'Module temporel créatif'}
for tier in range(1,6): labels[f'tier_{tier}_accelerator']=f'Module temporel · Tier {tier}'
others=''.join(card(labels[key],png(f'unchanged-{key}-26.png',labels[key]),
                    'Modèle et texture actuels, sans modification.','unchanged','Inchangé') for key in unchanged_names)
page='''<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Temporal · Vue d’ensemble des designs</title><style>
*{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;padding:26px;background:var(--background,#fff);color:var(--foreground,#171717);font-family:var(--font-sans,system-ui)}.eyebrow{font-size:11px;letter-spacing:2px;color:var(--muted-foreground,#666)}h1{font-size:27px;margin:9px 0}h2{font-size:19px;margin:0}h3{font-size:14px;margin:0 0 7px}p{font-size:13px;line-height:1.65;color:var(--muted-foreground,#666)}.lead{max-width:820px}.summary{display:flex;gap:7px;flex-wrap:wrap;margin:16px 0}.summary span,.tag{font-size:10px;border:1px solid var(--border,#ddd);border-radius:4px;padding:4px 7px}.tag{display:inline-block;margin-bottom:2px}nav{display:flex;flex-wrap:wrap;gap:7px;margin:18px 0 26px}nav a{padding:7px 11px;border-radius:5px;text-decoration:none;font-size:12px;background:var(--secondary,#eee);color:var(--secondary-foreground,#333);border:1px solid var(--border,#ddd)}nav a:hover{background:var(--accent,#ddd);color:var(--accent-foreground,#111)}section{margin-top:30px;scroll-margin-top:12px}.sectionhead{display:flex;align-items:center;gap:12px;margin-bottom:14px}.sectionhead span{font-size:11px;color:var(--muted-foreground,#666);font-family:var(--font-mono,monospace)}.grid{display:grid;gap:14px}.two{grid-template-columns:repeat(2,minmax(0,1fr))}.three{grid-template-columns:repeat(3,minmax(0,1fr))}.five{grid-template-columns:repeat(5,minmax(0,1fr))}.card{border:1px solid var(--border,#ddd);border-radius:8px;overflow:hidden;background:var(--card,#fff);color:var(--card-foreground,#171717)}.stage{height:218px;background:#14212b;display:flex;justify-content:center;align-items:center}.stage img{width:240px;max-width:100%;max-height:100%;object-fit:contain;image-rendering:pixelated}.stage svg{width:240px;max-width:100%;max-height:100%;image-rendering:pixelated}.guides{display:none}.caption{padding:14px}.caption p{margin:0;font-size:12px}.link .stage{height:192px}.upgrade .stage{height:150px}.upgrade .stage svg{width:122px;height:122px}.upgrade h3{font-size:12px}.upgrade .caption{padding:12px}.upgrade .caption p{font-size:11px}.shield .stage svg{width:174px;height:174px}.protector .stage img{width:280px}.profile{display:flex;align-items:center;gap:20px;margin-top:14px;padding:12px 16px;border:1px solid var(--border,#ddd);border-radius:8px}.profile .mini{background:#14212b;line-height:0;border-radius:5px}.profile img{width:200px;max-width:100%;image-rendering:pixelated}.profile p{margin:0;max-width:530px}.uirow{display:grid;grid-template-columns:minmax(280px,560px) 1fr;gap:24px;align-items:center}.mockup{background:#14212b;padding:18px;border-radius:8px}.mockup svg{display:block;width:100%;image-rendering:pixelated}.uirow ul{padding-left:18px}.uirow li{font-size:13px;line-height:1.7;margin:10px 0}.note{border-left:3px solid var(--border,#ddd);padding:12px;margin-top:24px;font-size:12px}.sectionnote{margin:0 0 14px;font-size:12px}@media(max-width:1000px){.five{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:700px){body{padding:16px}.three{grid-template-columns:1fr}.two{grid-template-columns:repeat(2,minmax(0,1fr))}.five{grid-template-columns:repeat(2,minmax(0,1fr))}.uirow{grid-template-columns:1fr}.profile{flex-direction:column;align-items:stretch}.profile .mini{text-align:center}.stage{height:200px}}
</style><body><div class="eyebrow">TEMPORAL / COLLECTION DES DESIGNS RETRAVAILLÉS</div><h1>La preview complète</h1><p class="lead">Les designs retravaillés et <b>tous les autres objets actuels</b> réunis. Seul ajustement : le bouclier ressort moins du bloc, avec un relief divisé par deux. Le module de protection et la dernière base validée restent inchangés.</p><div class="summary"><span>20 objets / blocs représentés</span><span>1 nouvelle UI</span><span>Dernière base du protecteur validée</span><span>Aucun build</span></div><nav><a href="#links">Links</a><a href="#machines">Machines</a><a href="#upgrades">Upgrades</a><a href="#protection">Protection</a><a href="#interface">UI générateur</a><a href="#others">Autres objets</a></nav>
<section id="links"><div class="sectionhead"><span>01</span><h2>Target Links</h2></div><div class="grid two">LINKS</div></section>
<section id="machines"><div class="sectionhead"><span>02</span><h2>Controller & Fuel Generator</h2></div><div class="grid two">MACHINES</div></section>
<section id="upgrades"><div class="sectionhead"><span>03</span><h2>Les cinq upgrades</h2></div><p class="sectionnote">Dernières versions des sprites : grille ajustée, branches alignées, chevrons nets, infini centré entre ses attaches et pieds du créatif raccourcis.</p><div class="grid five">UPGRADES</div></section>
<section id="protection"><div class="sectionhead"><span>04</span><h2>Protection · bouclier au sablier</h2></div><div class="grid three">PROTECTION</div><div class="profile"><div class="mini">PROFILE</div><p><b>Profil de la base retenue.</b><br>Bordure étroite et hauteur du socle conservées. Le bouclier garde son dessin et sa largeur, mais son épaisseur en relief est réduite de 50 %. Les relais ne changent pas. Aucun mouvement ni pièce flottante.</p></div></section>
<section id="interface"><div class="sectionhead"><span>05</span><h2>Fuel Generator · interface</h2></div><div class="uirow"><div class="mockup">UI</div><div><ul><li><b>Combustible et combustion à gauche.</b></li><li><b>Réserve et jauge RF à droite.</b></li><li>Inventaire en bas ; fond et coins accordés aux autres écrans.</li><li>Valeurs illustratives : 65 000 / 100 000 RF, 80 RF/t, combustion à 64 %.</li><li>Aucun changement du fonctionnement validé.</li></ul></div></div></section>
<section id="others"><div class="sectionhead"><span>06</span><h2>Les autres objets · inchangés</h2></div><p class="sectionnote">Clocks, wrench et les six variantes d’accélérateurs. Ces rendus utilisent les modèles et textures actuels, sans nouvelle proposition de design.</p><div class="grid three">OTHERS</div></section>
<p class="note"><b>PREVIEW D’ENSEMBLE, PAS UNE CAPTURE EN JEU.</b> Les visuels validés sont rassemblés depuis les brouillons, sans remplacement des ressources du mod et sans build. Intégration, orientation à la pose, police et éclairage réels restent à vérifier en jeu. Les objets non retouchés sont maintenant représentés dans la dernière section et marqués « Inchangé ».</p></body></html>'''
for key,value in [('LINKS',links),('MACHINES',machines),('UPGRADES',upgrades),('PROTECTION',protection),('PROFILE',profile),('UI',ui),('OTHERS',others)]:
    # Only replace exact standalone placeholders, never words in headings/CSS.
    page=page.replace('>'+key+'<','>'+value+'<')
assert all('>'+key+'<' not in page for key in ('LINKS','MACHINES','UPGRADES','PROTECTION','PROFILE','UI','OTHERS'))
assert len(page.encode('utf-8'))<512*1024
path=Path(os.environ['ORCA_CHAT_SCRATCH_DIR'])/'temporal-complete-preview-26.html'
path.write_text(page,encoding='utf-8')
print(path)
print(f'{len(page.encode("utf-8"))} bytes; 11 revised + 9 unchanged objects/blocks + generator UI; protector shield relief halved in draft 25; no game mutations.')
