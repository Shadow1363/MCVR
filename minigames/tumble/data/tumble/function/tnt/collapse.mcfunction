execute unless block ~ ~-1 ~ sand run return run kill @s
execute unless block ~ ~-2 ~ tnt run return run kill @s
setblock ~ ~ ~ air
setblock ~ ~-1 ~ air
setblock ~ ~-2 ~ air
particle minecraft:block{block_state:"minecraft:sand"} ~ ~ ~ 0.25 0.1 0.25 0.02 5
kill @s
