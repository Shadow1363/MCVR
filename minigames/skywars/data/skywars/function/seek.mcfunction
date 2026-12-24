execute unless block ~ ~ ~ air if block ~ ~1 ~ air run return run function skywars:reward
scoreboard players remove #scan internal 1
execute if score #scan internal matches 1.. positioned ~ ~-1 ~ run return run function skywars:seek
execute if score @s sw_play matches 29 run loot give @s loot skywars:copper0
execute if score @s sw_play matches 15 run give @s leather_chestplate[dyed_color=16737996]
