"""Import a user-provided Airshow save for local testing. Excludes entities and player data."""
from skywars_map import *
import shutil
root,out=map(Path,sys.argv[1:])
game=Path(__file__).resolve().parents[1]/'bedwars'
game.mkdir(exist_ok=True)
level=nb.load(root/'level.dat')
d=level['Data']
assert list(d['spawn']['pos'])==[0,118,0]
blocks={}
def read(chunk,x,z):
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
                blocks[p]=v
files=scan(root,0,0,120,read)
for k in ['Player','singleplayer_uuid','LastPlayed','ServerBrands','WasModded']:d.pop(k,None)
d['LevelName']=nb.String('Airshow')
d['GameType']=nb.Int(2)
d['difficulty_settings']['difficulty']=nb.String('normal')
d['DataPacks']['Enabled']=nb.List[nb.String](['vanilla'])
mid='airshow'
spawn=(0,118,0)
files['level.dat']=serialize(level)
files['data/minecraft/world_gen_settings.dat']=(root/'data/minecraft/world_gen_settings.dat').read_bytes()
rules=nb.Compound({'minecraft:respawn_radius':nb.Int(0),'minecraft:immediate_respawn':nb.Byte(1),'minecraft:spawn_mobs':nb.Byte(0),'minecraft:pvp':nb.Byte(0)})
files['data/minecraft/game_rules.dat']=serialize(nb.File({'DataVersion':d['DataVersion'],'data':rules}))
path=out/(mid+'-map.zip')
with zipfile.ZipFile(path,'w') as archive:
    for k,v in sorted(files.items()):archive.writestr(zipfile.ZipInfo(k),v,compress_type=zipfile.ZIP_DEFLATED)
pin=dict(url='bundled:'+mid,algorithm='SHA-256',hash=hashlib.sha256(path.read_bytes()).hexdigest(),size=path.stat().st_size)
pts=[point('lobby','lobby',spawn)]
for color in 'red blue cyan lime yellow gray white pink'.split():
    beds=[p for p,v in blocks.items() if v==color+'_bed']
    assert len(beds)==2
    x,y,z=max(beds,key=lambda p:max(abs(p[0]),abs(p[2])))
    assert max(abs(x),abs(z))==77
    dx,dz=x//77 if abs(x)==77 else 0,z//77 if abs(z)==77 else 0
    for kind,n,i in [('bed',0,0),('spawn',6,0),('forge',9,0),('shop',7,-5),('upgrades',7,5)]:
        p=(x+dx*n+dz*i,y,z+dz*n-dx*i)
        assert (p[0],y-1,p[2]) in blocks and (kind in ('bed','shop','upgrades') or p not in blocks)
        if kind in ('shop','upgrades'):
            for h in (0,-1):
                assert blocks.get((p[0]+dx*h,y-1,p[2]+dz*h))=='sea_lantern'
                assert blocks.get((p[0]+dx*h,y,p[2]+dz*h)) in (None,'gray_carpet') and (p[0]+dx*h,y+1,p[2]+dz*h) not in blocks
        pts.append(point(kind,color+'_'+kind,p))
for kind in ('diamond','emerald'):
    gens=sorted(p for p,v in blocks.items() if v==kind+'_block' and p[1]<70)
    assert len(gens)==4
    for i,(x,y,z) in enumerate(gens):pts.append(point(kind,kind+str(i),(x,y+1,z)))
opts=[dict(key=k,label=l,objective='global',values=v,labels=t) for k,l,v,t in [
 ('pace','Match clock',[1,2,5],['Normal','Double speed','Quick test']),
 ('respawn','Respawn delay',[5,3,1],['5 seconds','3 seconds','1 second']),
 ('income','Base resources',[1,2],['Normal','Double']),
 ('dragons','Sudden death',[1,0],['Dragons','No dragons']),
 ('auto_tools','Auto Tools',[0,1],['Off','On'])]]
meta=dict(schema=1,id='bedwars',title='BedWars',version='26.3',hint='Use wool to choose a team. Protect your bed and eliminate rival teams.',detect='bedwars:start',trigger=105,settings=opts,presets={'Standard':[1,5,1,1,0],'Rush':[2,3,2,1,1],'Quick test':[5,1,2,0,1]},worlds=[dict(id=mid,title='Airshow',map=pin,points=pts)])
(game/'game.json').write_text(json.dumps(meta,indent=2)+'\n')
(game/'previews').mkdir(exist_ok=True)
for dest in ['pack.png','previews/airshow.png']:shutil.copyfile(root/'icon.png',game/dest)
