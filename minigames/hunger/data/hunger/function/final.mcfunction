kill @e[type=ender_pearl]
execute as @a[tag=hg_alive] run function hunger:map/pads
function hunger:map/final
worldborder damage buffer 0
worldborder damage amount 4
scoreboard players set #time internal 0
execute store result bossbar hunger:clock max run scoreboard players get #left internal
bossbar set hunger:clock color red
title @a times 4 40 10
title @a title {"text":"Sudden death","color":"red"}
execute as @a at @s run playsound minecraft:entity.ender_dragon.growl master @s ~ ~ ~ 0.5 1
