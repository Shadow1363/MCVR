advancement revoke @s only manhunt:enderman
execute unless score period internal matches 1 run return 0
execute unless entity @s[tag=mh_playing] run return 0
execute if score pearls global matches 2 run give @s minecraft:ender_pearl
execute if score pearls global matches 1 if predicate manhunt:half run give @s minecraft:ender_pearl
