execute as @a[tag=tb_alive] at @s if block ~ ~ ~ minecraft:stone_pressure_plate if block ~ ~-1 ~ minecraft:sand if block ~ ~-2 ~ minecraft:tnt align xyz positioned ~0.5 ~ ~0.5 unless entity @e[type=marker,tag=tb_crack,distance=..0.2] run summon marker ~ ~ ~ {Tags:["tb_crack"]}
scoreboard players add @e[type=marker,tag=tb_crack] tb_age 1
execute as @e[type=marker,tag=tb_crack,x=-37,y=26,z=-37,dx=74,dy=40,dz=74] at @s if score @s tb_age >= delay global run function tumble:tnt/collapse
kill @e[type=tnt,x=-37,y=26,z=-37,dx=74,dy=40,dz=74]
