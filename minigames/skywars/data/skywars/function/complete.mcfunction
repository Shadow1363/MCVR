kill @e[type=!player]
scoreboard players set #verified internal 0
function skywars:map/verify
execute unless score #verified internal matches 1 run return run function skywars:fail
function skywars:map/stations
gamerule block_drops true
gamerule entity_drops true
gamerule tnt_explodes true
scoreboard players set period internal -1
scoreboard players set #mcvr_return internal 0
tellraw @a {"text":"Arena ready • Hold D-pad Right to start.","color":"green"}
