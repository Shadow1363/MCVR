"""Regenerate map dispatch, reset batches, kits and weighted loot for SkyWars."""
from pathlib import Path
import json
import skywars_kits, chest_slots

ROOT=Path(__file__).resolve().parents[1]/'skywars'
D=ROOT/'data/skywars'
def fn(path,*lines):
    file=D/'function'/(path+'.mcfunction')
    file.parent.mkdir(parents=True,exist_ok=True)
    file.write_text('\n'.join(lines)+'\n')

def table(name,*groups):
    pools=[]
    for rolls,items in groups:
        entries=[]
        for raw in items.split():
            key,_,weight=raw.partition('*')
            key,_,amount=key.partition(':')
            item,_,enchant=key.partition('+')
            e=dict(type='minecraft:item',name='minecraft:'+item,weight=int(weight or 1))
            if amount:e['modifier']=dict(type='minecraft:set_count',count=int(amount))
            if enchant:
                key,_,level=enchant.partition('=')
                levels={'minecraft:'+key:int(level or 1)}
                if item=='enchanted_book':
                    e['modifier']=dict(type='minecraft:set_components',components={'minecraft:stored_enchantments':levels})
                else:
                    e['modifier']=dict(type='minecraft:set_enchantments',enchantments=levels)
            entries.append(e)
        pools.append(dict(rolls=rolls,entries=entries))
    file=D/'loot_table'/(name+'.json')
    file.parent.mkdir(exist_ok=True)
    file.write_text(json.dumps(dict(type='minecraft:chest',pools=pools),indent=2)+'\n')

def loot():
    table('disc',(1,'music_disc_cat music_disc_blocks music_disc_chirp music_disc_far'))
    chest_slots.generate(D,'skywars',8)
    normal='leather_chestplate*3 leather_boots*2 golden_helmet chainmail_leggings*2 iron_boots'
    mid='iron_chestplate iron_leggings iron_helmet iron_boots diamond_boots'
    best='diamond_helmet+protection diamond_boots+protection iron_chestplate+protection iron_leggings+protection'
    extra='egg:8 snowball:12 cooked_beef:4*3 fishing_rod flint_and_steel cobweb:2 water_bucket lava_bucket bow arrow:4*2 arrow:8*2 arrow:16 iron_pickaxe experience_bottle:8*3 experience_bottle:16*2 experience_bottle:32 lapis_lazuli:8*3'
    xp='experience_bottle:8*3 experience_bottle:16*2 experience_bottle:32'
    for mode in [0,1]:
        sword='stone_sword*4 iron_sword' if not mode else 'iron_sword*2 diamond_sword'
        blocks=' '.join(f'{block}:{qty}' for block in ('stone','oak_planks') for qty in (8,16,32,64))
        table(f'oxidized{mode}',(1,blocks),(1,sword),(1,mid if mode else normal),(2,extra))
        # Keep starter islands basic. Higher tiers roll one weighted equipment reward.
        outer='iron_sword*6 iron_axe*5 bow+power*4 crossbow*3 stone_spear*3 shield*2 enchanted_book+protection*2 enchanted_book+sharpness*2 breeze_rod*3 trident'
        inner='iron_sword+sharpness*5 iron_pickaxe*3 bow+power*4 crossbow+quick_charge*3 iron_spear*3 shield*2 enchanted_book+protection=2*2 enchanted_book+sharpness=2*2 trident*2 breeze_rod*3'
        center='fishing_rod+knockback*4 bow+power*5 diamond_pickaxe*4 crossbow+multishot*3 iron_spear+lunge*3 shield+unbreaking*2 enchanted_book+sharpness=2*2 enchanted_book+protection=2*2 heavy_core*3'
        if mode:
            outer=outer.replace('stone_spear','iron_spear').replace('crossbow','crossbow+quick_charge')
            inner=inner.replace('iron_sword','diamond_sword').replace('iron_spear','diamond_spear').replace('iron_pickaxe','diamond_pickaxe')+' heavy_core*2'
            center=center.replace('iron_spear+lunge','diamond_spear+lunge').replace('heavy_core*3','heavy_core*4')+' diamond_sword+sharpness*4'
        table(f'weathered{mode}',(1,blocks),(1,mid if not mode else best),(1,outer),(3,extra+' golden_apple ender_pearl wind_charge:2 tnt:2'))
        table(f'exposed{mode}',(2,best if mode else mid),(2,extra+' ender_pearl*2 golden_apple*2'),(1,inner))
        table(f'copper{mode}',(2,best if not mode else 'diamond_chestplate+protection diamond_leggings+protection '+best),
              (1,'ender_pearl ender_pearl:2' if not mode else 'ender_pearl:3 ender_pearl:4'),
              (1,'golden_apple golden_apple:2 golden_apple:3'),(1,center),
              (1,'arrow:4 arrow:8 arrow:16'),(1,xp),(1,'lapis_lazuli:8'))
    for tier in ['oxidized','weathered','exposed','copper']:
        fn('loot/'+tier,'data remove block ~ ~ ~ Items',*[f'execute if score pool global matches {m} run loot insert ~ ~ ~ loot skywars:{tier}{m}' for m in [0,1]],'function skywars:loot/shuffle')

def arena(world):
    name=world['id']
    pts=world['points']
    def coords(kind):return [tuple(p[k] for k in 'xyz') for p in pts if p['kind']==kind]
    (cx,cy,cz),=coords('lobby')
    r=coords('edge')[0][0]-cx
    x0,z0,x1,z1=cx-r,cz-r,cx+r,cz+r
    pads=coords('spawn')
    n=len(pads)
    base='map/'+name+'/'
    def emit(key,*lines):fn(base+key,*lines)
    emit('hub',f'spawnpoint @s {cx} {cy} {cz}',f'tp @s {cx+.5} {cy} {cz+.5} 0 0')
    emit('guard',f'execute unless entity @s[x={cx-5},y={cy-1},z={cz-5},dx=10,dy=5,dz=10] run function skywars:map/hub')
    emit('init',f'worldborder center {cx+.5} {cz+.5}',f'worldborder set {2*r+1}',f'forceload add {x0} {z0} {x1} {z1}',f'scoreboard players set #pads internal {n}')
    chunks=[f'execute unless loaded {x*16} 1 {z*16} run return 0' for x in range(x0//16,x1//16+1) for z in range(z0//16,z1//16+1)]
    emit('check',*chunks,'scoreboard players set #ready internal 1')
    refill=[]
    verify=[]
    for tier in ['oxidized','weathered','exposed','copper']:
        chest='waxed_'+('' if tier=='copper' else tier+'_')+'copper_chest'
        for x,y,z in coords(tier):
            refill.append(f'execute positioned {x} {y} {z} if block ~ ~ ~ {chest} run function skywars:loot/{tier}')
            verify.append(f'execute unless block {x} {y} {z} {chest} run return 0')
    emit('refill',*refill)
    stations=[]
    for kind in ['enchanting_table','anvil']:
        for x,y,z in coords(kind):
            stations.append(f'setblock {x} {y} {z} {kind}')
    emit('stations',*(stations or ['# No stations for this map']))
    for x,y,z in pads:verify.append(f'execute unless block {x} {y} {z} waxed_copper_grate run return 0')
    emit('verify',*verify,'scoreboard players set #verified internal 1')
    emit('rotate',f'execute store result score #offset internal run random value 0..{n-1}')
    # Face center once on arrival. During countdown keep the seat without changing the camera.
    emit('hold',*[f'execute if score @s sw_seat matches {i} positioned {x+.5} {y+1} {z+.5} unless entity @s[distance=..0.12] run tp @s ~ ~ ~' for i,(x,y,z) in enumerate(pads)])
    emit('pads',*[f'execute if score @s sw_seat matches {i} run tp @s {x+.5} {y+1} {z+.5} facing {cx+.5} {y+1} {cz+.5}' for i,(x,y,z) in enumerate(pads)])
    def cage(x,y,z,block):
        return f'fill {x-1} {y} {z-1} {x+1} {y+3} {z+1} {block}'
    # A selector tests the whole hitbox, so teleporting feet one block
    # below it retriggers forever. Let collision handle the ceiling instead.
    # The round reset already clears this layer along with bridges.
    top=cy-10
    width=max(1,32768//(2*r+1))
    ceiling=[f'fill {x} {top} {z0} {min(x+width-1,x1)} {top} {z1} barrier keep'
             for x in range(x0,x1+1,width)]
    emit('cages',*ceiling,*[cage(*p,'glass hollow') for p in pads])
    emit('open',*[cage(*p,'air') for p in pads])
    # Diamond-free reward positions above the island surface, never replace a build.
    emit('bonus',*[f'execute if score @s sw_seat matches {i} positioned {x} {y-1} {z} run function skywars:bonus' for i,(x,y,z) in enumerate(pads)])
    emit('limits',f'execute as @a[tag=sw_alive] at @s unless entity @s[x={x0},y=-16,z={z0},dx={2*r},dy={cy+6},dz={2*r}] run kill @s')
    # Clear all buildable space, including bridges. One bounded slab per tick.
    steps=[]
    for x in range(x0,x1+1,16):
        for y in range(cy-6,-65,-10):
            steps.append(f'fill {x} {max(-64,y-9)} {z0} {min(x+15,x1)} {y} {z1} air strict')
    steps.extend(f'function skywars:{base}restore/{i}' for i in range(len(list((D/'function'/base/'restore').glob('*.mcfunction')))))
    emit('rebuild',*[f'execute if score #step internal matches {i} run {step}' for i,step in enumerate(steps)],'scoreboard players add #step internal 1',f'execute if score #step internal matches {len(steps)} run function skywars:complete')
    return ['stations','hub','guard','init','check','refill','verify','rotate','pads','hold','cages','open','bonus','limits','rebuild']

def main():
    game=json.loads((ROOT/'game.json').read_text())
    names=[]
    for world in game['worlds']:
        keys=arena(world)
        names.append(world['id'])
    fn('map/select','scoreboard players set #arena internal 0',*[f'execute if data storage mcvr:world config{{id:"{name}"}} run scoreboard players set #arena internal {i}' for i,name in enumerate(names,1)],'execute unless data storage mcvr:world config.id run scoreboard players set #arena internal 1')
    for key in keys:
        fn('map/'+key,*[f'execute if score #arena internal matches {i} run function skywars:map/{name}/{key}' for i,name in enumerate(names,1)])
    skywars_kits.generate(fn,D)
    loot()
if __name__=='__main__':main()
