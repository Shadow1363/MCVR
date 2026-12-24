"""Verify every scatter pattern including partially populated chests."""
import json,re
from pathlib import Path
root=Path(__file__).resolve().parents[1]
for game in ('hunger','skywars'):
    data=root/game/'data'/game
    loot=data/'function/loot'
    tables=[json.loads(f.read_text()) for f in (data/'loot_table').rglob('*.json')]
    count=max(sum(p['rolls'] for p in t['pools']) for t in tables)
    patterns=[]
    for line in (loot/'shuffle.mcfunction').read_text().splitlines():
        if 'run function' not in line:continue
        slots=list(map(int,re.findall(r's\d+:(\d+)',line)))
        assert len(set(slots))==len(slots)>=count
        patterns.append(slots)
    assert len(patterns)==27
    for i in range(count):assert {row[i] for row in patterns}==set(range(27))
    for file in loot.glob('*.mcfunction'):
        s=file.read_text()
        if 'loot insert' in s:assert s.rstrip().endswith(f'function {game}:loot/shuffle')
    print('PASS',game,count,'rolls, 27 collision-free layouts')
def amounts(name):
    return {e['modifier']['count'] for t in tables for p in t['pools'] for e in p['entries'] if e['name']=='minecraft:'+name}
assert amounts('stone')==amounts('oak_planks')=={8,16,32,64}
assert amounts('arrow')=={4,8,16}
assert amounts('experience_bottle')=={8,16,32}
print('PASS SkyWars material, arrow and XP quantities')
