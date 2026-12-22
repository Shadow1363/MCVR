function hunger:map/border
worldborder damage amount 0.2
worldborder damage buffer 5
function hunger:map/wipe
kill @e[type=item]
kill @e[type=arrow]
kill @e[type=trident]
kill @e[type=ender_pearl]
kill @e[type=experience_orb]
kill @e[type=wind_charge]
clear @a
tag @a remove hg_alive
tag @a remove hg_ready
team leave @a
scoreboard players set period internal 3
scoreboard players set #mcvr_return internal 1
