execute if score radius global matches 1 if predicate tumble:wide run fill ~-1 ~ ~-1 ~1 ~ ~1 air replace snow_block
execute if block ~ ~ ~ snow_block run setblock ~ ~ ~ air
particle minecraft:snowflake ~ ~ ~ 0.35 0.2 0.35 0.05 8
tag @s add tb_hit
