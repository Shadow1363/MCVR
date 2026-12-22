execute if score #edge internal matches 38 run title @a title {"text":"Sudden death","color":"red"}
bossbar set tumble:clock name "Sudden death • Keep moving inward"
bossbar set tumble:clock color red
scoreboard players remove #edge internal 1
execute if score #edge internal matches ..-1 run return run function tumble:stop
execute store result storage tumble:temp edge.r int 1 run scoreboard players get #edge internal
function tumble:strip with storage tumble:temp edge
