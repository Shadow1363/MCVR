execute store result storage lavarising:respawn x double 0.015625 run scoreboard players get @s mcvr_x
execute store result storage lavarising:respawn y double 0.015625 run scoreboard players get @s mcvr_y
execute store result storage lavarising:respawn z double 0.015625 run scoreboard players get @s mcvr_z
execute if score @s mcvr_dim matches 0 in minecraft:overworld run function lavarising:spawn/teleport with storage lavarising:respawn
execute if score @s mcvr_dim matches 1 in minecraft:the_nether run function lavarising:spawn/teleport with storage lavarising:respawn
execute if score @s mcvr_dim matches 2 in minecraft:the_end run function lavarising:spawn/teleport with storage lavarising:respawn
