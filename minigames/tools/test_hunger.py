"""Regression checks for each Hunger Games map, loot profile and match schedule."""
from pathlib import Path
import re,json
from collections import Counter

root=Path(__file__).resolve().parents[1]/'hunger'
game=json.loads((root/'game.json').read_text())
folder=root/'data/hunger/function'
def read(name):
    return (folder/(name+'.mcfunction')).read_text()
for f in folder.rglob('*.mcfunction'):
    for ref in re.findall('function hunger:([a-z0-9_/]+)',f.read_text()):
        assert read(ref).strip()
for index,w in enumerate(game['worlds'],1):
    key=w['id']
    assert (root/'previews'/(key+'.png')).read_bytes().startswith(b'\x89PNG')
    assert 'config{id:"'+key+'"} run scoreboard players set #arena internal '+str(index) in read('map/select')
    prefix='map/'+key+'/'
    points=w['points']
    pads={(p['x'],p['y'],p['z']) for p in points if p['kind']=='spawn'}
    assert len(pads)==8 and len(read(prefix+'pads').splitlines())==8
    size=int(read(prefix+'final').split()[-1])
    cx,cz=map(float,read(prefix+'final').splitlines()[0].split()[2:])
    for x,y,z in pads:
        assert f'tp @s {x+.5} {y+1} {z+.5} facing' in read(prefix+'pads')
        assert max(abs(x+.5-cx),abs(z+.5-cz))<size/2
    counts=Counter(p['kind'] for p in points)
    if key=='cavern':
        assert [counts[t] for t in ('lapis','iron','gold')]==[8,10,4]
    for p in points:
        if p['kind'] not in ('lapis','iron','gold'):continue
        coord=' '.join(str(p[k]) for k in 'xyz')
        assert f"positioned {coord} if block ~ ~ ~ chest if block ~ ~-1 ~ {p['kind']}_block run function hunger:loot/{p['kind']}" in read(prefix+'refill')
        assert f'data remove block {coord} Items' in read(prefix+'wipe')
for pool in ('legacy','modern','buffed'):
    rolls=[]
    for tier in ('lapis','iron','gold'):
        def table(suffix):
            name=pool+'/'+tier+suffix
            assert 'loot hunger:'+name in read('loot/'+tier)
            d=json.loads((folder.parent/'loot_table'/(name+'.json')).read_text())
            return sum(p['rolls'] for p in d['pools'])
        rolls.append(table(''))
        assert table('_bonus')==rolls[-1]+2
    assert rolls==[2,3,4]
for s,value in zip(game['settings'],game['presets']['Classic']):
    assert f"scoreboard players set {s['key']} global {value}" in read('defaults')
refill,final=game['presets']['Classic'][3:5]
assert (refill,refill*2,refill*2+final)==(120,240,300)
assert 'matches 2..8' in read('start')
assert 'fire_spread_radius_around_player 0' in read('prepare')
assert 'fire_spread_radius_around_player 0' in (root.parent/'tumble/data/tumble/function/prepare.mcfunction').read_text()
assert all(s['key'] != 'shrink' for s in game['settings'])
assert all(len(v)==len(game['settings']) for v in game['presets'].values())
assert 'function hunger:map/final' in read('final')
assert 'function hunger:map/border' in read('end')
assert 'worldborder set 33' in read('map/cavern/final').splitlines()
assert 'worldborder set 153' in read('map/cavern/border').splitlines()
for file in folder.rglob('*.mcfunction'):
    for line in file.read_text().splitlines():
        if 'worldborder set ' in line:
            assert re.fullmatch(r'worldborder set [0-9]+',line),line
print('PASS fixed deathmatch and lobby border reset')
print('PASS Hunger Games map markers, spawn bounds, tier rolls, refill schedule and fire rules')
