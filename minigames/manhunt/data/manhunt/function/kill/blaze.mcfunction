advancement revoke @s only manhunt:blaze
execute unless score period internal matches 1 run return 0
execute unless entity @s[tag=mh_playing] run return 0
execute if score rods global matches 2 run give @s minecraft:blaze_rod
execute if score rods global matches 1 if predicate manhunt:half run give @s minecraft:blaze_rod
