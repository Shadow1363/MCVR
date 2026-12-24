"""Build an offline Hunger Games arena from a reviewed 26.3 save. Requires nbtlib and numpy."""
from pathlib import Path
import argparse, gzip, hashlib, io, json, math, re, zipfile, zlib
import numpy as np
import nbtlib as nb

GAME = Path(__file__).resolve().parents[1] / 'hunger'
TIERS = {'lapis_block':'lapis', 'iron_block':'iron', 'gold_block':'gold'}
REGION = 'dimensions/minecraft/overworld/region/'

def serialize(file):
    buf = io.BytesIO()
    file.write(buf)
    return gzip.compress(buf.getvalue(), mtime=0)

def scan(root, cx, cz, radius, transform=None):
    """Only materialize marker positions and the sections directly under chests."""
    files, lamps, chests = {}, [], {}
    for region in sorted((root/REGION).glob('r.*.mca')):
        rx,rz = map(int,region.name.split('.')[1:3])
        raw = region.read_bytes()
        out = bytearray(8192)
        for i in range(1024):
            x,z = (rx*32+i%32)*16,(rz*32+i//32)*16
            if not (cx-radius-32 <= x <= cx+radius+16 and cz-radius-32 <= z <= cz+radius+16):
                continue
            pos = 4*i
            offset = int.from_bytes(raw[pos:pos+3],'big')*4096
            if not offset:
                continue
            size = int.from_bytes(raw[offset:offset+4],'big')
            if raw[offset+4]!=2 or size<2 or offset+4+size>len(raw):
                raise ValueError('Save the entire map in 26.3 with standard zlib region compression.')
            chunk = nb.File.parse(io.BytesIO(zlib.decompress(raw[offset+5:offset+4+size])))
            if (chunk['xPos']*16,chunk['zPos']*16)!=(x,z):
                raise ValueError('Misplaced chunk')
            if transform: transform(chunk,x,z)
            sections = {}
            for section in chunk.get('sections',[]):
                if 'block_states' not in section:
                    continue
                state = section['block_states']
                palette = state['palette']
                names = [str(p if isinstance(p,str) else p.get('id',p.get('',p.get('Name','')))).removeprefix('minecraft:') for p in palette]
                if not any(t in names for t in (*TIERS,'waxed_copper_bulb','chest','trapped_chest')):
                    continue
                bits = max(4,(len(names)-1).bit_length())
                per = 64//bits
                ids = np.zeros(4096,dtype=int)
                if len(names)>1:
                    words = np.asarray(state['data'],dtype=np.uint64)
                    ids = ((words[:,None]>>np.arange(0,per*bits,bits,dtype=np.uint64))&((1<<bits)-1)).ravel()[:4096].astype(int)
                sections[int(section['Y'])] = (names,ids,palette)
            for sy,(names,ids,palette) in sections.items():
                for index,name in enumerate(names):
                    if name not in ('waxed_copper_bulb','chest','trapped_chest'):
                        continue
                    for j in np.flatnonzero(ids==index).tolist():
                        pt = (x+j%16,sy*16+j//256,z+j//16%16)
                        if max(abs(pt[0]-cx),abs(pt[2]-cz))>radius:
                            continue
                        if name=='waxed_copper_bulb':
                            p = palette[index]
                            if not isinstance(p,str) and str(p.get('properties',{}).get('lit'))=='true':
                                lamps.append(pt)
                        else:
                            below = sections.get(sy if j>=256 else sy-1)
                            under = below[0][below[1][(j-256)%4096]] if below else ''
                            if under in TIERS:
                                if name!='chest':raise ValueError(f'Use a regular chest at {pt}')
                                chests[pt]=TIERS[under]
            # Strip old inventories and loot from the template, including unmarked containers.
            for be in chunk.get('block_entities',[]):
                if 'command_block' in str(be['id']):raise ValueError('Remove command blocks before import')
                for key in ('LootTable','LootTableSeed','Items'):
                    be.pop(key,None)
            buf=io.BytesIO()
            chunk.write(buf)
            payload=b'\x02'+zlib.compress(buf.getvalue())
            record=len(payload).to_bytes(4,'big')+payload
            blocks=math.ceil(len(record)/4096)
            out[pos:pos+4]=(len(out)//4096).to_bytes(3,'big')+bytes([blocks])
            out.extend(record.ljust(blocks*4096,b'\0'))
        if len(out)>8192:
            files[REGION+region.name]=out
    if transform: return files
    if len(lamps)!=8:raise ValueError(f'Expected 8 lit waxed copper bulbs, found {len(lamps)}')
    if set(chests.values())!=set(TIERS.values()):raise ValueError('Provide all three chest tiers')
    if any((x+dx,y,z+dz) in chests for x,y,z in chests for dx,dz in [(1,0),(0,1)]):
        raise ValueError('Use single chests')
    return files,sorted(lamps),chests

def point(kind,label,xyz):
    return dict(kind=kind,id=label,dimension='overworld',x=xyz[0],y=xyz[1],z=xyz[2])

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument('save',type=Path)
    ap.add_argument('id')
    ap.add_argument('title')
    ap.add_argument('output',type=Path)
    ap.add_argument('--radius',type=int,default=76)
    args=ap.parse_args()
    if not re.fullmatch('[a-z][a-z0-9_]{0,30}',args.id) or not 16<=args.radius<=112:
        raise ValueError('Invalid map name or radius')
    root=args.save
    level=nb.load(root/'level.dat')
    data=level['Data']
    if data['Version']['Name']!='26.3':raise ValueError('Save in Java 26.3 first')
    spawn=tuple(map(int,data['spawn']['pos']))
    cx,cy,cz=spawn
    files,lamps,chests=scan(root,cx,cz,args.radius)
    for key in ['Player','singleplayer_uuid','LastPlayed','ServerBrands','WasModded']:
        data.pop(key,None)
    data['LevelName']=nb.String(args.title)
    data['GameType']=nb.Int(0)
    data['difficulty_settings']['difficulty']=nb.String('normal')
    data['DataPacks']['Enabled']=nb.List[nb.String](['vanilla'])
    files['level.dat']=serialize(level)
    files['data/minecraft/world_gen_settings.dat']=(root/'data/minecraft/world_gen_settings.dat').read_bytes()
    rules=nb.Compound({'minecraft:respawn_radius':nb.Int(0),'minecraft:fire_spread_radius_around_player':nb.Int(0),
                       'minecraft:immediate_respawn':nb.Byte(1),'minecraft:spawn_mobs':nb.Byte(0),
                       'minecraft:tnt_explodes':nb.Byte(0),'minecraft:pvp':nb.Byte(0)})
    files['data/minecraft/game_rules.dat']=serialize(nb.File({'DataVersion':data['DataVersion'],'data':rules}))
    if (root/'icon.png').exists():files['icon.png']=(root/'icon.png').read_bytes()
    path=args.output/(args.id+'-map.zip')
    with zipfile.ZipFile(path,'w') as z:
        for k,v in sorted(files.items()):z.writestr(zipfile.ZipInfo(k),v,compress_type=zipfile.ZIP_DEFLATED)
    pin=dict(url='bundled:'+args.id,algorithm='SHA-256',hash=hashlib.sha256(path.read_bytes()).hexdigest(),size=path.stat().st_size)
    points=[point('lobby','lobby',spawn),point('edge','edge',(cx+args.radius,cy,cz))]
    points.extend(point('spawn','pad'+str(i),pt) for i,pt in enumerate(lamps))
    points.extend(point(tier,'box'+str(i),pt) for i,(pt,tier) in enumerate(sorted(chests.items())))
    entry=dict(id=args.id,title=args.title,map=pin,points=points)
    catalog=GAME/'game.json'
    game=json.loads(catalog.read_text())
    for i,old in enumerate(game['worlds']):
        if old['id']==args.id:
            game['worlds'][i]=entry
            break
    else:game['worlds'].append(entry)
    catalog.write_text(json.dumps(game,indent=2)+'\n')
    print(args.title,len(lamps),'pads',len(chests),'marked chests',path)

if __name__=='__main__':main()
