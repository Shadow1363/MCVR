"""Scatter rolled stacks without splitting them or overwriting an occupied slot."""
import random

def generate(root, namespace, rolls):
    folder=root/'function/loot'
    folder.mkdir(parents=True,exist_ok=True)
    # A shuffled Latin square gives every roll each possible slot exactly once.
    rng=random.Random(111)
    positions=rng.sample(range(27),27)
    offsets=rng.sample(range(27),rolls)
    lines=[f'data modify storage {namespace}:chest items set from block ~ ~ ~ Items',
           'execute store result score #slot internal run random value 0..26']
    for i in range(27):
        slots=[positions[(i+offset)%27] for offset in offsets]
        lines.append(f'execute if score #slot internal matches {i} run function {namespace}:loot/scatter {{'+
                     ','.join(f's{j}:{slot}' for j,slot in enumerate(slots))+'}')
    lines.extend([f'data modify block ~ ~ ~ Items set from storage {namespace}:chest items',
                  f'data remove storage {namespace}:chest items'])
    (folder/'shuffle.mcfunction').write_text('\n'.join(lines)+'\n')
    (folder/'scatter.mcfunction').write_text(''.join(
        f'$data modify storage {namespace}:chest items[{i}].Slot set value $(s{i})b\n' for i in range(rolls)))
