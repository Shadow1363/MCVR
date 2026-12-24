"""Generate 26.3 chest loot tables. Each roll selects one weighted entry."""
from pathlib import Path
import json, chest_slots

ROOT=Path(__file__).resolve().parents[1]/'hunger/data/hunger'
pools=['legacy','modern','buffed']
tiers=['lapis','iron','gold']
# Each entry is (item, weight, optional stack count). Negative counts are enchantment levels.
base=[
 [('wooden_sword',20),('wooden_axe',12),('leather_boots',14),('leather_helmet',14),('leather_leggings',8),('stone_sword',4),('bow',6),('fishing_rod',6)],
 [('stone_sword',18),('stone_axe',10),('chainmail_leggings',12),('chainmail_helmet',10),('chainmail_boots',10),('chainmail_chestplate',8),('iron_sword',4),('bow',10),('iron_boots',4)],
 [('iron_sword',13),('iron_axe',7),('iron_chestplate',9),('iron_leggings',9),('iron_boots',10),('iron_helmet',10),('bow',8, -5),('diamond_sword',1),('golden_apple',5),('trident',1)]
]
extras=[
 [('apple',9,2),('bread',8,2),('arrow',16,4),('snowball',10,4),('cooked_porkchop',6)],
 [('cooked_beef',9,3),('arrow',16,6),('snowball',5,6),('golden_apple',2),('experience_bottle',4,3)],
 [('golden_apple',8),('cooked_beef',10,4),('arrow',12,8),('experience_bottle',6,5)]
]
modern=[
 [('wind_charge',5,2),('crossbow',2)],
 [('crossbow',10),('shield',6),('wind_charge',8,3),('ender_pearl',3),('trident',1),('breeze_rod',5)],
 [('crossbow',9,-6),('shield',8),('trident',3),('wind_charge',8,5),('ender_pearl',6,2),('heavy_core',4)]
]
buffed=[
 [('stone_sword',12,-5),('iron_axe',7,-4),('chainmail_chestplate',8,-5)],
 [('iron_sword',14,-9),('iron_axe',10,-8),('iron_pickaxe',5,-7),('iron_helmet',9,-9),('iron_leggings',9,-7),('bow',9,-9)],
 [('iron_sword',16,-18),('iron_axe',14,-16),('iron_chestplate',14,-15),('iron_leggings',12,-13),('bow',10,-15),('diamond_boots',5,-8),('diamond_sword',3,-9)]
]

def entry(name,weight,count=1):
    e=dict(type='minecraft:item',name='minecraft:'+name,weight=weight)
    if count>1:e['modifier']=dict(type='minecraft:set_count',count=count)
    if count<0:e['modifier']=dict(type='minecraft:enchant_with_levels',levels=-count,options='#minecraft:on_random_loot')
    return e

def generate():
    chest_slots.generate(ROOT,'hunger',6)
    for tier,name in enumerate(tiers):
        commands=['data remove block ~ ~ ~ Items']
        for pool,style in enumerate(pools):
            gear=base[tier]+(modern[tier] if pool else [])+(buffed[tier] if pool==2 else [])
            for rich in [False,True]:
                path=style+'/'+name+('_bonus' if rich else '')
                target=ROOT/('loot_table/'+path+'.json')
                target.parent.mkdir(exist_ok=True,parents=True)
                table=dict(type='minecraft:chest',pools=[
                    dict(rolls=1+tier+int(rich),entries=[entry(*item) for item in gear]),
                    dict(rolls=1+int(rich),entries=[entry(*item) for item in extras[tier]])
                ])
                target.write_text(json.dumps(table,indent=2)+'\n')
                phase='2' if rich else '0..1'
                commands.append(f'execute if score pool global matches {pool} if score #wave internal matches {phase} run loot insert ~ ~ ~ loot hunger:{path}')
        commands.append('function hunger:loot/shuffle')
        (ROOT/('function/loot/'+name+'.mcfunction')).write_text('\n'.join(commands)+'\n')

if __name__=='__main__':generate()
