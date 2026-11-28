"""Freeze approved preview pixels/geometry as reproducible production input (no PNG conversion dependency)."""
import json
from pathlib import Path
import xml.etree.ElementTree as ET
import machine_design_v2 as machine

HERE=Path(__file__).resolve().parent
DRAFT=HERE/'.machine-design-preview'

def svg_pixels(name):
    root=ET.fromstring((DRAFT/name).read_text(encoding='utf-8'))
    p=[[None]*32 for _ in range(32)]
    for e in root:
        if e.tag.rsplit('}',1)[-1]!='rect' or 'fill' not in e.attrib:continue
        x,y,w,h=[int(e.get(k)) for k in ('x','y','width','height')]
        for j in range(y,y+h):
            for i in range(x,x+w):p[j][i]=e.get('fill')
    return p

# These functions are pure, and the approved board renders exactly these meshes.
meshes={key:parts for key,name,note,parts in json.loads((DRAFT/'meshes.json').read_text())}
assert meshes['temporal_controller']==machine.controller()
assert meshes['fuel_generator']==machine.generator()
assert meshes['target_link']==machine.link()
assert meshes['advanced_target_link']==machine.link(True)
machine.cube=lambda textures:textures
machine.sprite=lambda image:image
sprites={name:svg_pixels(f'upgrade-polished-{i}.svg') for i,name in enumerate([
    'expansion_matrix','range_extender','speed_booster','creative_speed_booster','efficiency_upgrade'])}
for i in range(6):sprites[f'tier_{i+1}_accelerator' if i<5 else 'creative_accelerator']=svg_pixels(f'tier-module-30-{i}.svg')
sprites['target_link']=machine.link();sprites['advanced_target_link']=machine.link(True)
protector=json.loads((DRAFT/'protection-emitter-25.json').read_text())
sprites['protection_module']=protector['module']
data={'approval':'Modules 30; upgrades polished; machines v2; shield emblem 13 and emitter 25. Approved by user before integration.',
      'sprites':sprites,'machines':{'temporal_controller':machine.controller(),'fuel_generator':machine.generator()},
      'protector':protector['floor']}
path=HERE/'art/approved-0.12.json';path.parent.mkdir(exist_ok=True)
path.write_text(json.dumps(data,separators=(',',':'))+'\n',encoding='utf-8')
print(path, '—',len(sprites),'flat sprites; two cube machines; exact beveled static protector')
