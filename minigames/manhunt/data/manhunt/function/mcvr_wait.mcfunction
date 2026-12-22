# Only live, respawned players count down. Do not change the role of a winner.
execute unless score period internal matches 0..2 run return run scoreboard players reset @s mcvr_wait
execute if score @s mcvr_wait matches 60 at @s run function manhunt:spawn/capture
execute unless entity @s[gamemode=spectator] run gamemode spectator @s
execute if score @s mcvr_wait matches 41..60 run title @s actionbar {"text":"Respawn in 3","color":"gold"}
execute if score @s mcvr_wait matches 21..40 run title @s actionbar {"text":"Respawn in 2","color":"gold"}
execute if score @s mcvr_wait matches 1..20 run title @s actionbar {"text":"Respawn in 1","color":"gold"}
scoreboard players remove @s mcvr_wait 1
execute if score @s mcvr_wait matches 0 run function manhunt:spawn/return
execute if score @s mcvr_wait matches 0 run gamemode survival @s
execute if score @s mcvr_wait matches 0 if entity @s[team=mh_hunter] at @s run function manhunt:compass/give
