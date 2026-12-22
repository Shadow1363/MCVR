execute if dimension minecraft:overworld run data modify storage manhunt:tracking target.dim set value "minecraft:overworld"
execute if dimension minecraft:the_nether run data modify storage manhunt:tracking target.dim set value "minecraft:the_nether"
execute if dimension minecraft:the_end run data modify storage manhunt:tracking target.dim set value "minecraft:the_end"
execute store result storage manhunt:tracking target.x int 1 run data get entity @s Pos[0] 1
execute store result storage manhunt:tracking target.y int 1 run data get entity @s Pos[1] 1
execute store result storage manhunt:tracking target.z int 1 run data get entity @s Pos[2] 1
