"""Production export of user-approved pixels and exact static mesh. Python standard library only."""
import json
import math
from pathlib import Path

DATA=Path(__file__).with_name('art')/'approved-0.12.json'

def apply(root,write_json,save_png):
    art=json.loads(DATA.read_text(encoding='utf-8'))
    def png(path,image):
        size=len(image);assert size in (16,32,64)
        pixels=[]
        for y in range(64):
            for x in range(64):
                c=image[y*size//64][x*size//64]
                pixels.append(tuple(bytes.fromhex(c[1:]))+(255,) if c else (0,0,0,0))
        save_png(root/path,pixels,64,64)
    for name,image in art['sprites'].items():
        path=f'assets/temporal/models/item/{name}.json'
        model=json.loads((root/path).read_text());size=len(image);unit=16/size
        elements=[]
        # Horizontal same-color spans preserve every approved pixel while reducing quads.
        for y,row in enumerate(image):
            x=0
            while x<size:
                color=row[x]
                if not color:x+=1;continue
                end=x+1
                while end<size and row[end]==color:end+=1
                uv=[x*unit,y*unit,end*unit,(y+1)*unit]
                elements.append({'from':[x*unit,16-(y+1)*unit,7.75],
                                 'to':[end*unit,16-y*unit,8.25],
                                 'faces':{face:{'uv':uv,'texture':'#body'} for face in ('north','south','east','west','up','down')}})
                x=end
        model['elements']=elements
        write_json(path,model)
        png(f'assets/temporal/textures/item/{name}.png',image)
    for name,textures in art['machines'].items():
        refs={}
        for face,image in textures.items():
            tex=f'{name}_{face}';refs[face]=f'temporal:block/{tex}'
            png(f'assets/temporal/textures/block/{tex}.png',image)
        refs['particle']=refs['south']
        elements=[{'from':[0,0,0],'to':[16,16,16],
                   'faces':{face:{'uv':[0,0,16,16],'texture':'#'+face,'cullface':face} for face in textures}}]
        write_json(f'assets/temporal/models/block/{name}.json',{'parent':'minecraft:block/block','textures':refs,'elements':elements})
        old=json.loads((root/f'assets/temporal/models/item/{name}.json').read_text())
        write_json(f'assets/temporal/models/item/{name}.json',{'parent':f'temporal:block/{name}','display':old['display']})
        # Legacy atlas stays valid for packs/particles; no face samples it anymore.
        png(f'assets/temporal/textures/block/{name}.png',textures['south'])
        png(f'assets/temporal/textures/item/{name}.png',textures['south'])
    export_protector(root,art['protector'],write_json,save_png)


def export_protector(root,parts,write_json,save_png):
    # OBJ handles the approved sloping octagonal bevel exactly, without stair-step approximation.
    colors=sorted({p['color'] for p in parts});assert len(colors)<=64
    pixels=[(0,0,0,255)]*(64*64)
    for i,c in enumerate(colors):
        rgba=tuple(bytes.fromhex(c[1:]))+(255,)
        for y in range(i//8*8,i//8*8+8):
            for x in range(i%8*8,i%8*8+8):pixels[y*64+x]=rgba
    save_png(root/'assets/temporal/textures/block/temporal_protector.png',pixels,64,64)
    obj=['# Approved static emitter 25. Coordinates in blocks.','mtllib temporal_protector.mtl','o stasis_emitter']
    for i in range(len(colors)):obj.append(f'vt {(i%8*8+4)/64} {1-(i//8*8+4)/64}')
    obj.append('usemtl body');vertex=0;normal=0
    for part in parts:
        if 'mesh' in part:faces=part['mesh']
        else:
            x,y,z=part['from'];X,Y,Z=part['to']
            faces=[[(x,y,z),(x,Y,z),(X,Y,z),(X,y,z)],[(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)],
                   [(x,y,z),(x,y,Z),(x,Y,Z),(x,Y,z)],[(X,y,z),(X,Y,z),(X,Y,Z),(X,y,Z)],
                   [(x,y,z),(X,y,z),(X,y,Z),(x,y,Z)],[(x,Y,z),(x,Y,Z),(X,Y,Z),(X,Y,z)]]
        for face in faces:
            # OBJ's quad baker needs triangles/quads, not arbitrary octagonal ngons.
            polygons=[face] if len(face)<=4 else [[face[0],face[i],face[i+1]] for i in range(1,len(face)-1)]
            for polygon in polygons:
                a,b,c=polygon[:3];u=[b[i]-a[i] for i in range(3)];v=[c[i]-a[i] for i in range(3)]
                n=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]]
                length=math.sqrt(sum(t*t for t in n));assert length>0
                obj.append('vn '+' '.join(f'{t/length:.8f}' for t in n));normal+=1
                indices=[]
                for point in polygon:
                    assert all(0<=t<=16 for t in point)
                    obj.append('v '+' '.join(f'{t/16:.8f}' for t in point));vertex+=1
                    indices.append(f'{vertex}/{colors.index(part["color"])+1}/{normal}')
                obj.append('f '+' '.join(indices))
    folder=root/'assets/temporal/models/block';folder.mkdir(parents=True,exist_ok=True)
    (folder/'temporal_protector.obj').write_text('\n'.join(obj)+'\n')
    (folder/'temporal_protector.mtl').write_text('newmtl body\nKa 0 0 0\nKd 1 1 1\nmap_Kd #body\n')
    write_json('assets/temporal/models/block/temporal_protector.json',{
        'parent':'minecraft:block/block','loader':'neoforge:obj','model':'temporal:models/block/temporal_protector.obj',
        'automatic_culling':False,'shade_quads':True,'flip_v':True,'emissive_ambient':False,
        'textures':{'body':'temporal:block/temporal_protector','particle':'#body'}})
    write_json('assets/temporal/models/item/temporal_protector.json',{'parent':'temporal:block/temporal_protector'})
    rotations={'up':{},'down':{'x':180},'north':{'x':90},'south':{'x':90,'y':180},
               'east':{'x':90,'y':90},'west':{'x':90,'y':270}}
    write_json('assets/temporal/blockstates/temporal_protector.json',{'variants':{
        f'facing={face}':{'model':'temporal:block/temporal_protector',**rotation} for face,rotation in rotations.items()}})
