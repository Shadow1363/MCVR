"""Compile reviewed Hunger Games map coordinates to bounded, static 26.3 commands."""
import json
from pathlib import Path
from math import ceil

ROOT=Path(__file__).resolve().parents[1]/'hunger'
DEST=ROOT/'data/hunger/function'
TIERS=('lapis','iron','gold')

def put(name,commands):
    target=DEST/(name+'.mcfunction')
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_text('\n'.join(commands)+'\n')

def xyz(point):
    return point['x'],point['y'],point['z']

def build(world):
    points=world['points']
    lobby,=[xyz(p) for p in points if p['kind']=='lobby']
    edge,=[xyz(p) for p in points if p['kind']=='edge']
    pads=[xyz(p) for p in points if p['kind']=='spawn']
    boxes=[(*xyz(p),p['kind']) for p in points if p['kind'] in TIERS]
    assert len(set(pads))==len(pads)==8 and {box[3] for box in boxes}==set(TIERS)
    lx,ly,lz=lobby
    cx=(min(p[0] for p in pads)+max(p[0] for p in pads)+1)/2
    cz=(min(p[2] for p in pads)+max(p[2] for p in pads)+1)/2
    # Always seat the next contender on the pad farthest from the seated group.
    ordered=[pads.pop(0)]
    while pads:
        point=max(pads,key=lambda p:min((p[0]-a[0])**2+(p[2]-a[2])**2 for a in ordered))
        ordered.append(point)
        pads.remove(point)
    pads=ordered
    side=2*ceil(max(max(abs(x+.5-cx),abs(z+.5-cz)) for x,y,z in pads))+7
    radius=edge[0]-lx
    assert 16<=radius<=112 and side<2*radius
    path='map/'+world['id']+'/'
    put(path+'lobby',[f'spawnpoint @s {lx} {ly} {lz}',f'tp @s {lx+.5} {ly} {lz+.5} 0 0'])
    put(path+'rescue',[f'execute unless entity @s[x={lx-4},y={ly-1},z={lz-4},dx=8,dy=5,dz=8] run function hunger:{path}lobby'])
    put(path+'hold',[f'execute if score @s hg_seat matches {i} positioned {x+.5} {y+1} {z+.5} unless entity @s[distance=..0.12] run tp @s ~ ~ ~' for i,(x,y,z) in enumerate(pads)])
    put(path+'pads',[f'execute if score @s hg_seat matches {i} run tp @s {x+.5} {y+1} {z+.5} facing {cx} {y+2} {cz}' for i,(x,y,z) in enumerate(pads)])
    chunks=sorted({(x//16,z//16) for x,_,z,*_ in pads+boxes})
    put(path+'prepare',[f'forceload add {x*16} {z*16}' for x,z in chunks])
    checks=[f'execute unless loaded {x*16} 0 {z*16} run return 0' for x,z in chunks]
    checks += [f'execute unless block {x} {y} {z} minecraft:waxed_copper_bulb[lit=true] run return 0' for x,y,z in pads]
    for x,y,z,tier in boxes:
        checks.extend([f'execute unless block {x} {y} {z} minecraft:chest run return 0',f'execute unless block {x} {y-1} {z} minecraft:{tier}_block run return 0'])
    put(path+'check',checks+['scoreboard players set #ready internal 1'])
    put(path+'border',[f'worldborder center {lx+.5} {lz+.5}',f'worldborder set {2*radius+1}'])
    put(path+'final',[f'worldborder center {cx} {cz}',f'worldborder set {side}'])
    put(path+'wipe',[f'data remove block {x} {y} {z} Items' for x,y,z,_ in boxes])
    put(path+'refill',[f'execute positioned {x} {y} {z} if block ~ ~ ~ chest if block ~ ~-1 ~ {tier}_block run function hunger:loot/{tier}' for x,y,z,tier in boxes])
    return path

def compile_maps():
    worlds=json.loads((ROOT/'game.json').read_text())['worlds']
    routes={k:[] for k in ('lobby','rescue','pads','hold','prepare','check','border','final','wipe','refill')}
    select=[]
    for n,world in enumerate(worlds,1):
        path=build(world)
        identity=world['id']
        select.append(f'execute if data storage mcvr:world config{{id:"{identity}"}} run scoreboard players set #arena internal {n}')
        for action in routes:
            routes[action].append(f'execute if score #arena internal matches {n} run function hunger:{path}{action}')
    # The standalone pack uses the first map. Verify all lamp and chest markers before play.
    select.append('execute unless data storage mcvr:world config.id run scoreboard players set #arena internal 1')
    put('map/select',select)
    for name,commands in routes.items():put('map/'+name,commands)

if __name__=='__main__':compile_maps()
