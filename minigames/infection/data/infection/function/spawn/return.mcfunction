execute store result storage infection:respawn x double 0.015625 run scoreboard players get @s mcvr_x
execute store result storage infection:respawn y double 0.015625 run scoreboard players get @s mcvr_y
execute store result storage infection:respawn z double 0.015625 run scoreboard players get @s mcvr_z
execute if score @s mcvr_dim matches 0 in minecraft:overworld run function infection:spawn/teleport with storage infection:respawn
execute if score @s mcvr_dim matches 1 in minecraft:the_nether run function infection:spawn/teleport with storage infection:respawn
execute if score @s mcvr_dim matches 2 in minecraft:the_end run function infection:spawn/teleport with storage infection:respawn
