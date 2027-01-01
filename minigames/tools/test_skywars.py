"""Check map, restore and seat invariants without touching a save."""
import json, re, math
from collections import Counter
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'skywars'
game=json.loads((root/'game.json').read_text())
folder=root/'data/skywars/function'
kits=json.loads((root/'data/skywars/kits.json').read_text())
assert len(kits)==len({k['name'] for k in kits})==35
for i in range(1,len(kits)+1):
    assert (folder/f'kit/{i}.mcfunction').stat().st_size>0
for path in folder.rglob('*.mcfunction'):
    for fn in re.findall(r'function skywars:([a-z0-9_/]+)',path.read_text()):
        assert (folder/(fn+'.mcfunction')).is_file(),(path,fn)
for w in game['worlds']:
    counts=Counter(p['kind'] for p in w['points'])
    n=counts['spawn']
    if w['id']=='vahido':
        assert counts==dict(spawn=12,oxidized=24,weathered=12,exposed=8,copper=4,lobby=1,edge=1)
    if w['id']=='stonehenge':
        assert counts==dict(spawn=12,oxidized=24,weathered=4,exposed=7,copper=3,enchanting_table=1,anvil=3,lobby=1,edge=1)
    for players in range(2,n+1):
        for offset in range(n):
            slots={(i*n//players+offset)%n for i in range(players)}
            assert len(slots)==players
    base=folder/'map'/w['id']
    lobby=next(p for p in w['points'] if p['kind']=='lobby')
    radius=next(p['x'] for p in w['points'] if p['kind']=='edge')-lobby['x']
    top=lobby['y']-10
    assert all(p['y']+3<top for p in w['points'] if p['kind']=='spawn')
    limits=(base/'limits.mcfunction').read_text()
    assert 'tp ' not in limits and 'run kill @s' in limits
    covered=set()
    for line in (base/'cages.mcfunction').read_text().splitlines():
        if not line.endswith(' barrier keep'):continue
        x,y,z,X,Y,Z=map(int,line.split()[1:7])
        assert y==Y==top and (X-x+1)*(Z-z+1)<=32768
        covered.update((a,b) for a in range(x,X+1) for b in range(z,Z+1))
    assert covered=={(lobby['x']+a,lobby['z']+b) for a in range(-radius,radius+1) for b in range(-radius,radius+1)}
    restore=(base/'rebuild.mcfunction').read_text().splitlines()
    for i,line in enumerate(restore[:-2]):
        assert f'matches {i} run ' in line
        if 'run fill' in line:
            coords=list(map(int,line.split('run fill ')[1].split()[:6]))
            assert math.prod(b-a+1 for a,b in zip(coords,coords[3:]))<=32768
    assert f'matches {len(restore)-2} run function skywars:complete' in restore[-1]
    print('PASS',w['title'],n,'seats, all rotations, kits, function links and',len(restore)-2,'bounded reset steps')
assert [k['name'] for k in kits[29:]]==['Crossbow','TNT Trapper','Wind Charge','Shield','Spearman','Totem']
for name in ['join','seat','pick']:
    assert '1..35' in (folder/(name+'.mcfunction')).read_text()
assert 'tnt 8' in (folder/'kit/31.mcfunction').read_text()
assert 'matches 10 run give @a[tag=sw_alive,scores={sw_play=32}] wind_charge 1' in (folder/'second.mcfunction').read_text()
assert 'skywars:totem -10' in (folder/'kit/35.mcfunction').read_text()
for name in ['second','join','seat']:
    assert 'modifier remove skywars:totem' in (folder/(name+'.mcfunction')).read_text()
for mode in [0,1]:
    for tier in ('oxidized','weathered','exposed','copper'):
        table=json.loads((folder.parent/f'loot_table/{tier}{mode}.json').read_text())
        items={e['name'].split(':')[1]:e for pool in table['pools'] for e in pool['entries']}
        if tier!='oxidized':
            assert {'crossbow','shield','enchanted_book'}<=items.keys()
            assert any(item.endswith('_spear') for item in items)
            assert 'minecraft:stored_enchantments' in items['enchanted_book']['modifier']['components']
        assert 'mace' not in items
        assert ('heavy_core' in items)==(tier=='copper' or (mode==1 and tier=='exposed'))
        assert ('breeze_rod' in items)==(tier in ('weathered','exposed'))
        if tier in ('weathered','exposed'):assert 'trident' in items
        if tier=='oxidized':assert {'flint_and_steel','cobweb'}<=items.keys()
print('PASS kit IDs, delays, health reset and equipment tiers')
