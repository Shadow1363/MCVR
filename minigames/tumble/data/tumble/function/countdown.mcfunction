execute if score #stage internal matches 0..7 run function tumble:clear
execute if score #stage internal matches 8 if score layout global matches 0 run function tumble:build/0_0_0
execute if score #stage internal matches 9 if score layout global matches 0 run function tumble:build/0_0_1
execute if score #stage internal matches 10 if score layout global matches 0 run function tumble:build/0_0_2
execute if score #stage internal matches 8 if score layout global matches 1 run function tumble:build/1_0_0
execute if score #stage internal matches 9 if score layout global matches 1 run function tumble:build/1_0_1
execute if score #stage internal matches 10 if score layout global matches 1 run function tumble:build/1_0_2
execute if score #stage internal matches 11 if score layout global matches 1 run function tumble:build/1_1_0
execute if score #stage internal matches 12 if score layout global matches 1 run function tumble:build/1_1_1
execute if score #stage internal matches 13 if score layout global matches 1 run function tumble:build/1_1_2
execute if score #stage internal matches 14 if score layout global matches 1 run function tumble:build/1_2_0
execute if score #stage internal matches 15 if score layout global matches 1 run function tumble:build/1_2_1
execute if score #stage internal matches 16 if score layout global matches 1 run function tumble:build/1_2_2
execute if score #stage internal matches 8 if score layout global matches 2 run function tumble:build/2_0_0
execute if score #stage internal matches 9 if score layout global matches 2 run function tumble:build/2_0_1
execute if score #stage internal matches 10 if score layout global matches 2 run function tumble:build/2_0_2
execute if score #stage internal matches 11 if score layout global matches 2 run function tumble:build/2_1_0
execute if score #stage internal matches 12 if score layout global matches 2 run function tumble:build/2_1_1
execute if score #stage internal matches 13 if score layout global matches 2 run function tumble:build/2_1_2
execute if score #stage internal matches 14 if score layout global matches 2 run function tumble:build/2_2_0
execute if score #stage internal matches 15 if score layout global matches 2 run function tumble:build/2_2_1
execute if score #stage internal matches 16 if score layout global matches 2 run function tumble:build/2_2_2
execute if score #stage internal matches 8 if score layout global matches 3 run function tumble:build/3_0_0
execute if score #stage internal matches 9 if score layout global matches 3 run function tumble:build/3_0_1
execute if score #stage internal matches 10 if score layout global matches 3 run function tumble:build/3_0_2
execute if score #stage internal matches 11 if score layout global matches 3 run function tumble:build/3_1_0
execute if score #stage internal matches 12 if score layout global matches 3 run function tumble:build/3_1_1
execute if score #stage internal matches 13 if score layout global matches 3 run function tumble:build/3_1_2
execute if score #stage internal matches 14 if score layout global matches 3 run function tumble:build/3_2_0
execute if score #stage internal matches 15 if score layout global matches 3 run function tumble:build/3_2_1
execute if score #stage internal matches 16 if score layout global matches 3 run function tumble:build/3_2_2
execute if score #stage internal matches 18..77 as @a[tag=tb_alive] run function tumble:position
execute if score #stage internal matches 18 run bossbar set tumble:clock name "Get ready"
execute if score #stage internal matches 18 run title @a times 0 17 3
execute if score #stage internal matches 18 run title @a title {"text":"3","color":"gold","bold":true}
execute if score #stage internal matches 18 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
execute if score #stage internal matches 38 run title @a times 0 17 3
execute if score #stage internal matches 38 run title @a title {"text":"2","color":"gold","bold":true}
execute if score #stage internal matches 38 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
execute if score #stage internal matches 58 run title @a times 0 17 3
execute if score #stage internal matches 58 run title @a title {"text":"1","color":"gold","bold":true}
execute if score #stage internal matches 58 as @a at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1
scoreboard players add #stage internal 1
execute if score #stage internal matches 78.. run function tumble:go
