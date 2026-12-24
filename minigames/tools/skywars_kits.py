"""Kit order is a persistent ID. Append new kits rather than renumbering."""
import json

def enchanted(item, ench):
    return item+'[enchantments={'+ench+'}]'

def bottle(effect, seconds, level=1, count=1, drink=False, extra='',name=''):
    effects=f'{{id:"minecraft:{effect}",amplifier:{level-1},duration:{seconds*20}}}'+extra
    label=',custom_name="'+name+'"' if name else ''
    return ('potion' if drink else 'splash_potion')+'[potion_contents={custom_effects:['+effects+']}'+label+']'

def leather(parts='hclb',color=None,ench={}):
    return {part:'leather_'+name+('['+','.join(x for x in [f'dyed_color={color}' if color!=None else '', 'enchantments={'+ench[part]+'}' if part in ench else ''] if x)+']' if color!=None or part in ench else '') for part,name in zip('hclb',['helmet','chestplate','leggings','boots']) if part in parts}

def generate(fn,root):
    entries=[]
    def kit(name,icon,summary,armor,*items):
        i=len(entries)+1
        entries.append(dict(name=name,icon=icon,summary=summary))
        lines=[f'item replace entity @s armor.{dict(h="head",c="chest",l="legs",b="feet")[k]} with {v}' for k,v in armor.items()]
        lines.extend('give @s '+v for v in items)
        if name=='Disco':lines.append('loot give @s loot skywars:disc')
        if name=='Sloth':lines.append('effect give @s slowness infinite 1 true')
        if name=='Totem':
            lines.extend(['item replace entity @s weapon.offhand with totem_of_undying',
                          'attribute @s minecraft:max_health modifier add skywars:totem -10 add_value',
                          'effect give @s instant_health 1 5 true',
                          'tellraw @s {"text":"Totem • Five hearts for 30 seconds","color":"gold"}'])
        if name=='Shield':lines.append('item replace entity @s weapon.offhand with shield')
        fn(f'kit/{i}',*lines)
    e=enchanted
    kit('Default','wooden_pickaxe','Wooden tools and sword • Leather chest',leather('c'),'wooden_pickaxe','wooden_axe','wooden_shovel','wooden_sword')
    kit('Rookie','glass','Full leather • Stone sword • 16 glass',leather(),'stone_sword','glass 16')
    kit('Armorer','golden_chestplate','Gold helmet and chestplate',dict(h='golden_helmet',c='golden_chestplate'))
    kit('Armorsmith','anvil','Diamond helm • Anvil • Books • 64 XP',dict(h='diamond_helmet'),'anvil','enchanted_book[stored_enchantments={protection:2,sharpness:1}]','experience_bottle 64','enchanted_book[stored_enchantments={power:1}]')
    kit('Cactus','cactus','Thorns V leather • 8 cacti • 16 sand',leather('hc',ench=dict.fromkeys('hc','thorns:5,unbreaking:5')),'cactus 8','sand 16')
    kit('Disco','jukebox','Leather • Jukebox • Disc • 24 notes',leather(ench=dict(h='projectile_protection:2',b='feather_falling:2')),'jukebox','note_block 24')
    kit('Enchanter','enchanting_table','Gold legs and boots • Table • 64 XP • 8 shelves',dict(l='golden_leggings',b='golden_boots'),'enchanting_table','experience_bottle 64','bookshelf 8')
    kit('Pharaoh','beacon','Beacon • 42 emerald blocks • Gold helm',dict(h='golden_helmet',**leather('cl',16777215)),'beacon','emerald_block 42')
    kit('Sloth','jungle_log','Permanent Slowness II • 3 splashes • Leather',leather(),'jungle_log 4',bottle('slowness',5,2)+' 3')
    kit('Knight','golden_sword','Sharpness II gold sword • Protection helm',dict(h=e('golden_helmet','protection:1')),e('golden_sword','sharpness:2,unbreaking:5'))
    kit('Hunter','bow','Power I bow • 8 arrows',{},e('bow','power:1'),'arrow 8')
    kit('Baseball Player','wooden_sword','Knockback I sword • Protection iron helm',dict(h=e('iron_helmet','protection:1')),e('wooden_sword','knockback:1'))
    kit('Farmer','egg','Projectile Protection III leggings • 16 eggs',dict(l=e('iron_leggings','projectile_protection:3')),'egg 16')
    kit('Fisherman','fishing_rod','Lure VII rod • Chain helm and leggings',dict(h=e('chainmail_helmet','respiration:2'),l='chainmail_leggings'),e('fishing_rod','unbreaking:10,luck_of_the_sea:10,lure:7'))
    kit('Princess','golden_helmet','Flame bow • 3 arrows • Dyed armor chest',dict(h=e('golden_helmet','protection:1')),e('bow','flame:1'),'arrow 3')
    kit('Snowman','snowball','16 snowballs • Sharpness II shovel • Pumpkin',leather('h',ench=dict(h='fire_protection:3')),'snowball 16','snow_block 2',e('iron_shovel','sharpness:2'),'carved_pumpkin','coal_block 16')
    kit('Magician','stick','Rabbit • Invisibility ×2 • Sharpness IV wand',leather('h'),'rabbit_spawn_egg',bottle('invisibility',10)+' 2','stick[custom_name="The Wand",enchantments={sharpness:4}]')
    kit('Grenade','creeper_spawn_egg','Charged creeper • Blast Protection IV',leather('cl',ench=dict.fromkeys('cl','blast_protection:4')),'creeper_spawn_egg[entity_data={id:"minecraft:creeper",powered:1b}]')
    kit('Scout','feather','Speed I ×2 • Iron boots • Wooden sword',dict(b='iron_boots'),'wooden_sword',bottle('speed',60,drink=True)+' 2')
    kit('Frog','lily_pad','Jump II and Speed I • 16 lily pads',dict(h='leather_helmet[dyed_color=5025616,custom_name="Frog’s Hat"]',**leather('clb',5025616)),bottle('jump_boost',45,2,extra=',{id:"minecraft:speed",duration:900}',name='Frog’s Potion'),'lily_pad 16')
    kit('Energix','blaze_powder','Strength I • Protection leggings',leather('l',ench=dict(l='protection:1')),bottle('strength',5,drink=True))
    kit('Healer','golden_apple','Healing ×3 • Regeneration ×2 • Golden apple',{},bottle('instant_health',1)+' 3',bottle('regeneration',33)+' 2','golden_apple')
    kit('Warlock','spider_eye','Damage ×2 • Weakness II ×2 • Poison',dict(c=e('leather_chestplate','protection:2'),b='chainmail_boots'),bottle('instant_damage',1)+' 2',bottle('weakness',10,2)+' 2',bottle('poison',10))
    kit('Batguy','bat_spawn_egg','Black leather • Blindness • 5 bats',leather(color=0),bottle('blindness',8),'bat_spawn_egg 5')
    kit('Pig Rider','saddle','Saddle • Pig • Protection IV helm',dict(h=e('golden_helmet','protection:4')),'saddle','pig_spawn_egg','carrot_on_a_stick','hay_block 16')
    kit('Ecologist','oak_log','Efficiency II axe • 24 logs • Protection legs',leather('l',ench=dict(l='protection:1')),e('stone_axe','efficiency:2,sharpness:1'),'oak_log 24')
    kit('Speleologist','iron_pickaxe','Efficiency III pick • 24 stone • Gold helm',dict(h='golden_helmet'),e('iron_pickaxe','efficiency:3,sharpness:1,unbreaking:3'),'stone 24')
    kit('Engineer','piston','Pistons • Redstone • Cobwebs • Traps',dict(h='golden_helmet'),*[v+' 64' for v in 'tripwire_hook piston slime_ball redstone lever dispenser gunpowder sand gravel arrow'.split()],'cobweb 8','flint_and_steel 4')
    kit('Enderchest','ender_chest','Golden apple • Mid chest after 60 seconds',{},'golden_apple')
    kit('Crossbow','crossbow','Crossbow • 5 arrows • No armor',{},'crossbow','arrow 5')
    kit('TNT Trapper','tnt','8 TNT • 4 pressure plates • 2 levers',{},'tnt 8','stone_pressure_plate 4','lever 2','redstone 8')
    kit('Wind Charge','wind_charge','One charge after 10s • Feather Falling II',leather('b',ench={'b':'feather_falling:2'}),'wooden_sword')
    kit('Shield','shield','Offhand shield • Wooden axe',{},'wooden_axe')
    kit('Spearman','stone_spear','Stone spear • Leather boots',leather('b'),'stone_spear')
    kit('Totem','totem_of_undying','Offhand totem • Five hearts for 30s',{})
    assert len(entries)==35  # Last slot of the 36-slot menu is Confirm.
    (root/'kits.json').write_text(json.dumps(entries,indent=2)+'\n')
    fn('grant',*[f'execute if score @s sw_play matches {i} run function skywars:kit/{i}' for i in range(1,len(entries)+1)])
    fn('pick',*[f'execute if score @s sw_pick matches {i} run tellraw @s {json.dumps({"text":"Kit selected • "+v["name"],"color":"green"})}' for i,v in enumerate(entries,1)],
       'execute if score @s sw_pick matches 1..35 run scoreboard players operation @s sw_kit = @s sw_pick',
       'scoreboard players set @s sw_pick 0')
