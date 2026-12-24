scoreboard players set period internal 1
execute as @a[tag=sw_alive] run function skywars:grant
tag @a[tag=sw_alive] add sw_falling
effect give @a[tag=sw_alive] resistance 4 4 true
gamemode survival @a[tag=sw_alive]
function skywars:map/open
execute as @a[tag=sw_alive,scores={sw_play=15}] run function skywars:map/bonus
execute if score grace global matches 0 run gamerule pvp true
title @a title {"text":"GO!","color":"green"}
bossbar set skywars:clock color blue
execute store result bossbar skywars:clock max run scoreboard players get #count internal
execute store result score #left internal if entity @a[tag=sw_alive]
function skywars:bar
