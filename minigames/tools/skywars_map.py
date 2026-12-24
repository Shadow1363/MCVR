"""Import a reviewed 26.3 floating arena. Never edit the input save."""
import sys, copy
from collections import Counter
from hunger_map import Path, json, nb, np, math, scan, point, serialize, zipfile, hashlib

GAME=Path(__file__).resolve().parents[1]/'skywars'
TIERS=dict(zip(('waxed_'+s+'copper_chest' for s in ['oxidized_','weathered_','exposed_','']),['oxidized','weathered','exposed','copper']))

def pos(p):
    return ' '.join(map(str,p))

def boxes(blocks):
    # Merge adjacent identical blocks in three dimensions, keeping exact chest states.
    left=blocks.copy()
    for a in sorted(blocks,key=lambda p:(p[1],p[2],p[0])):
        if a not in left: continue
        name=left[a]
        end=list(a)
        def cells():
            import itertools
            return itertools.product(*(range(l,r+1) for l,r in zip(a,end)))
        if 'chest' not in name:
            for axis in (0,2,1):
                end[axis]+=1
                while all(left.get(p)==name for p in cells() if p[axis]==end[axis]):
                    end[axis]+=1
                end[axis]-=1
        for p in cells():del left[p]
        yield ('setblock '+pos(a) if a==tuple(end) else 'fill '+pos(a)+' '+pos(end))+' '+name+' strict'
    assert not left

def glass_hub(chunk,x,z,spawn):
    """Build a protected observation room in one empty section of the copy."""
    cx,cy,cz=spawn
    if x>cx+5 or z>cz+5 or x+15<cx-5 or z+15<cz-5:return 0
    assert (cy-1)//16==(cy+4)//16
    section=next(s for s in chunk['sections'] if int(s['Y'])==cy//16)
    state=section['block_states']
    assert list(state['palette'])==['minecraft:air'], 'Choose an empty section for the hub'
    state['palette']=nb.List[nb.String](['minecraft:air','minecraft:white_stained_glass','minecraft:barrier'])
    words=np.zeros(256,dtype=np.uint64)
    count=0
    for xx in range(max(x,cx-5),min(x+16,cx+6)):
        for zz in range(max(z,cz-5),min(z+16,cz+6)):
            dist=max(abs(xx-cx),abs(zz-cz))
            for yy in range(cy-1,cy+5):
                if dist<5 and cy<=yy<cy+4:continue
                tile=1 if yy==cy-1 or (dist==5 and yy==cy) else 2
                idx=(yy%16)*256+(zz-z)*16+xx-x
                words[idx//16]|=np.uint64(tile<<(4*(idx%16)))
                count+=1
    state['data']=nb.LongArray(words.view(np.int64))
    # Let Minecraft recompute the affected height maps and lighting.
    chunk.pop('Heightmaps',None)
    chunk.pop('isLightOn',None)
    return count

def main(root,config,out):
    cfg=json.loads(config.read_text())
    mid=cfg['id']
    import re
    assert re.fullmatch('[a-z][a-z0-9_]{0,30}',mid)
    level=nb.load(root/'level.dat')
    d=level['Data']
    assert d['Version']['Name']=='26.3'
    spawn=tuple(map(int,d['spawn']['pos']))
    if 'glassHub' in cfg:
        spawn=tuple(cfg['glassHub'])
        d['spawn']['pos']=nb.IntArray(spawn)
    hub_blocks=0
    cx,cy,cz=spawn
    r=cfg['radius']
    assert 16<=r<=96 and cfg['padY']+14<cy
    edits={tuple(p):('waxed_copper_grate','air') for p in cfg.get('remove',[])}
    edits.update({tuple(p):('waxed_exposed_copper_chest','waxed_weathered_copper_chest') for p in cfg.get('balance',[])})
    blocks={}
    chests={}
    pads=[]
    def read(chunk,x,z):
        nonlocal hub_blocks
        if 'glassHub' in cfg:hub_blocks+=glass_hub(chunk,x,z,spawn)
        for sec in chunk['sections']:
            if 'block_states' not in sec:continue
            st=sec['block_states']
            pal=st['palette']
            def name(b):return str(b if isinstance(b,str) else b.get('id',b.get('',b.get('Name','')))).split(':')[-1]
            if len(pal)==1 and name(pal[0])=='air':continue
            bits=max(4,(len(pal)-1).bit_length())
            n=64//bits
            ids=np.zeros(4096,dtype=np.uint64)
            if len(pal)>1:
                ids=((np.array(st['data'],dtype=np.uint64)[:,None]>>np.arange(0,n*bits,bits,dtype=np.uint64))&((1<<bits)-1)).ravel()[:4096]
            air=next((i for i,b in enumerate(pal) if name(b)=='air'),-1)
            for j in np.flatnonzero(ids!=air).tolist():
                p=(x+j%16,int(sec['Y'])*16+j//256,z+j//16%16)
                b=pal[int(ids[j])]
                v=name(b)
                if p in edits:
                    old,new=edits.pop(p)
                    assert v==old
                    if new=='air':
                        assert air>=0
                        st['data']=st['data'].copy();word=int(st['data'][j//n])
                        shift=j%n*bits
                        st['data'][j//n]=nb.Long((word&~(((1<<bits)-1)<<shift))|(air<<shift))
                        continue
                    assert np.count_nonzero(ids==ids[j])==1
                    b['id']=nb.String('minecraft:'+new)
                    v=new
                if p[1]>=cy-5:continue
                assert max(abs(p[0]-cx),abs(p[2]-cz))<=r and p[1]>=0,p
                props={} if isinstance(b,str) else b.get('properties',{})
                if v in TIERS:
                    assert props.get('type','single')=='single'
                    chests[p]=TIERS[v]
                if v=='waxed_copper_grate' and p[1]==cfg['padY']:pads.append(p)
                blocks[p]=v+('['+','.join(f'{k}={val}' for k,val in props.items())+']' if props else '')
    files=scan(root,cx,cz,r,read)
    if 'glassHub' in cfg:assert hub_blocks==402, 'Missing hub chunks'
    assert not edits and 2<=len(pads)<=12 and set(chests.values())==set(TIERS.values())
    for x,y,z in pads:
        assert any((x,h,z) in blocks for h in range(y)) and all((x+i,y+h,z+k) not in blocks for i in range(-1,2) for k in range(-1,2) for h in range(1,5))
    pads.sort(key=lambda p:math.atan2(p[2]-cz,p[0]-cx))
    for k in ['Player','singleplayer_uuid','LastPlayed','ServerBrands','WasModded']:d.pop(k,None)
    d['LevelName']=nb.String(cfg['title'])
    d['GameType']=nb.Int(2)
    d['difficulty_settings']['difficulty']=nb.String('normal')
    d['DataPacks']['Enabled']=nb.List[nb.String](['vanilla'])
    files['level.dat']=serialize(level)
    files['data/minecraft/world_gen_settings.dat']=(root/'data/minecraft/world_gen_settings.dat').read_bytes()
    rules=nb.Compound({'minecraft:respawn_radius':nb.Int(0),'minecraft:immediate_respawn':nb.Byte(1),'minecraft:spawn_mobs':nb.Byte(0),'minecraft:pvp':nb.Byte(0)})
    files['data/minecraft/game_rules.dat']=serialize(nb.File({'DataVersion':d['DataVersion'],'data':rules}))
    path=out/(mid+'-map.zip')
    with zipfile.ZipFile(path,'w') as archive:
        for k,v in sorted(files.items()):archive.writestr(zipfile.ZipInfo(k),v,compress_type=zipfile.ZIP_DEFLATED)
    pin=dict(url='bundled:'+mid,algorithm='SHA-256',hash=hashlib.sha256(path.read_bytes()).hexdigest(),size=path.stat().st_size)
    pts=[point('lobby','lobby',spawn),point('edge','edge',(cx+r,cy,cz))]
    pts.extend(point('spawn','pad'+str(i),p) for i,p in enumerate(pads))
    pts.extend(point(v,'box'+str(i),p) for i,(p,v) in enumerate(sorted(chests.items())))
    for kind,positions in cfg.get('stations',{}).items():
        assert kind in ('enchanting_table','anvil')
        for i,(x,y,z) in enumerate(positions):
            assert (x,y,z) not in blocks and (x,y-1,z) in blocks
            pts.append(point(kind,kind+str(i),(x,y,z)))
    catalog=GAME/'game.json'
    game=json.loads(catalog.read_text())
    entry=dict(id=mid,title=cfg['title'],map=pin,points=pts)
    game['worlds']=[entry if w['id']==mid else w for w in game['worlds']]
    if entry not in game['worlds']:game['worlds'].append(entry)
    catalog.write_text(json.dumps(game,indent=2)+'\n')
    dest=GAME/'data/skywars/function/map'/mid/'restore'
    dest.mkdir(parents=True,exist_ok=True)
    lines=list(boxes(blocks))
    for i in range(0,len(lines),160):
        (dest/f'{i//160}.mcfunction').write_text('\n'.join(lines[i:i+160])+'\n')
    print(len(pads),Counter(chests.values()),len(blocks),len(lines),path)
if __name__=='__main__':main(*map(Path,sys.argv[1:]))
