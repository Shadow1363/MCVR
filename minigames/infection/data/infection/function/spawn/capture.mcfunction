# Save the live respawn position before spectator movement. Fixed point fits the world border.
execute store result score @s mcvr_x run data get entity @s Pos[0] 64
execute store result score @s mcvr_y run data get entity @s Pos[1] 64
execute store result score @s mcvr_z run data get entity @s Pos[2] 64
scoreboard players set @s mcvr_dim 0
execute if dimension minecraft:the_nether run scoreboard players set @s mcvr_dim 1
execute if dimension minecraft:the_end run scoreboard players set @s mcvr_dim 2
