scoreboard players set period internal 1
scoreboard players set #tick internal 0
scoreboard players operation #time internal = refill global
scoreboard players operation #shield internal = grace global
execute if score #shield internal matches 0 run gamerule pvp true
execute store result bossbar hunger:clock max run scoreboard players get refill global
effect clear @a[tag=hg_alive] minecraft:resistance
title @a title {"text":"GO!","color":"green","bold":true}
execute as @a at @s run playsound minecraft:block.note_block.pling master @s ~ ~ ~ 1 1.5
function hunger:clock
