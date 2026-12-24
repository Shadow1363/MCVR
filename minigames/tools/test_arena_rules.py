"""Check loot progression and preserve free look on every generated map."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
for id in ('skywars','hunger'):
    data=root/id/'data'/id
    fn=data/'function'
    game=json.loads((root/id/'game.json').read_text())
    assert f'{id}:map/hold' in (fn/'countdown.mcfunction').read_text()
    for world in game['worlds']:
        base=fn/'map'/world['id']
        hold=(base/'hold.mcfunction').read_text().splitlines()
        assert len(hold)==sum(p['kind']=='spawn' for p in world['points'])
        assert all('unless entity @s[distance=' in line and line.endswith('run tp @s ~ ~ ~') for line in hold)
    for file in (data/'loot_table').rglob('*.json'):
        assert 'minecraft:mace' not in file.read_text()
    if id=='hunger':
        assert 'difficulty normal' in (fn/'prepare.mcfunction').read_text()
        assert 'gamerule spawn_mobs false' in (fn/'prepare.mcfunction').read_text()
        for pool in ['modern','buffed']:
            for suffix in ['', '_bonus']:
                assert 'minecraft:breeze_rod' in (data/f'loot_table/{pool}/iron{suffix}.json').read_text()
                assert 'minecraft:heavy_core' in (data/f'loot_table/{pool}/gold{suffix}.json').read_text()
print('PASS countdown position guards, Normal difficulty and craft-only maces')
