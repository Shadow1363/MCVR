"""Check the packaged commands for every Tumble layout without a running server."""
from pathlib import Path
import re
import json
from itertools import product

root = Path(__file__).resolve().parents[1] / 'tumble'
functions = root / 'data/tumble/function'
def lines(name):
    return (functions / (name + '.mcfunction')).read_text().splitlines()

for name in ('inside','wide'):
    predicate = json.loads((root / f'data/tumble/predicate/{name}.json').read_text())
    assert predicate.get('type') == 'minecraft:location_check', "26.3 predicates require type"
    assert predicate['predicate']['dimension'] == 'minecraft:overworld'
assert 'function tumble:join' in '\n'.join(lines('world')).split('unless loaded')[0]
for source in functions.rglob('*.mcfunction'):
    for target in re.findall(r'function tumble:([a-z0-9_/]+)',source.read_text()):
        assert (functions / (target + '.mcfunction')).is_file(), target

def blocks(command):
    parts = command.split('fill ')[1].split()
    x,y,z,X,Y,Z = map(int,parts[:6])
    assert -37 <= x <= X <= 37 and 26 <= y <= Y <= 65 and -37 <= z <= Z <= 37
    assert (X-x+1)*(Y-y+1)*(Z-z+1) <= 32768
    return product(range(x,X+1),range(y,Y+1),range(z,Z+1))

cleared = set()
for cmd in lines('clear'):
    cleared.update(blocks(cmd))
assert len(cleared) == 75*75*40
for layout,mode in product(range(4),range(3)):
    world = {}
    for cmd in lines('countdown'):
        if f'layout global matches {layout} run function tumble:build/' not in cmd:
            continue
        for line in lines(cmd.split('tumble:')[1]):
            if ('unless score mode' in line) == (mode == 2):
                continue
            for point in blocks(line):
                assert point in cleared
                world[point] = line.split()[-1]
    pads = set()
    for line in lines(f'pads/{layout}'):
        x,y,z = map(float,line.split('tp @s ')[1].split()[:3])
        x,y,z = int(x-.5),int(y),int(z-.5)
        assert (x,y,z) not in pads
        pads.add((x,y,z))
        if mode == 2:
            assert [world[x,y-n,z] for n in range(3)] == ['stone_pressure_plate','sand','tnt']
        else:
            assert world[x,y-1,z] == 'snow_block'
    assert len(pads) == 16
    for r in reversed(range(38)):
        for line in lines('strip'):
            for point in blocks(line.replace('$(r)',str(r))):
                world.pop(point,None)
    assert not world
game = json.loads((root/'game.json').read_text())
for opt,value in zip(game['settings'],next(iter(game['presets'].values()))):
    assert f"scoreboard players set {opt['key']} global {value}" in lines('defaults')
print('PASS 12 arena combinations, 192 starting positions, sudden death and exact cleanup bounds')
