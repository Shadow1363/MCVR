execute as @a[tag=tb_alive,scores={tb_dead=1..}] run function tumble:out
execute as @a[tag=tb_alive] at @s unless entity @s[x=-37,y=25,z=-37,dx=74,dy=50,dz=74] run function tumble:out
execute as @a[tag=tb_alive] at @s if block ~ ~ ~ lava run function tumble:out
execute store result score #left internal if entity @a[tag=tb_alive]
execute if score #left internal matches 0..1 run return run function tumble:win
execute if score teams global matches 1 unless entity @a[tag=tb_alive,team=tb_red] run return run function tumble:win
execute if score teams global matches 1 unless entity @a[tag=tb_alive,team=tb_blue] run return run function tumble:win
execute if score mode global matches 2 run function tumble:tnt/tick
execute if score mode global matches 1 run function tumble:snow/tick
scoreboard players add #tick internal 1
execute if score #tick internal matches 20.. run function tumble:second
