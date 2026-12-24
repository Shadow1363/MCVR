execute as @a[tag=hg_alive] run function hunger:map/hold
title @a times 0 17 3
execute if score #stage internal matches 0 run title @a title {"text":"3","color":"gold","bold":true}
execute if score #stage internal matches 0 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
execute if score #stage internal matches 20 run title @a title {"text":"2","color":"gold","bold":true}
execute if score #stage internal matches 20 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
execute if score #stage internal matches 40 run title @a title {"text":"1","color":"gold","bold":true}
execute if score #stage internal matches 40 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
scoreboard players add #stage internal 1
execute if score #stage internal matches 60.. run function hunger:go
