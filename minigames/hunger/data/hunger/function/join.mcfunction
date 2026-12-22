tag @s remove hg_alive
tag @s add hg_ready
scoreboard players set @s hg_leave 0
team leave @s
clear @s
effect clear @s
gamemode adventure @s
function hunger:map/lobby
tellraw @s {"text":"Hunger Games • Hold D-pad Right or /trigger setup set 103 to start.","color":"gold"}
