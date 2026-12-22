tag @s remove tb_alive
tag @s add tb_ready
scoreboard players set @s tb_leave 0
team leave @s
clear @s
effect clear @s
gamemode adventure @s
spawnpoint @s 0 106 0
tp @s 0.5 106 0.5 0 0
tellraw @s {"text":"Tumble • Hold D-pad Right to start or use /trigger setup set 102.","color":"aqua"}
