execute unless score #loaded internal matches 1 run function tumble:prepare
# Seat first arrivals as soon as the lobby signature is loaded, before waiting for distant chunks.
execute if score period internal matches -1 as @a[scores={tb_leave=1..}] run tag @s remove tb_ready
execute if score period internal matches -1 as @a[tag=!tb_ready] run function tumble:join
execute if score period internal matches -1 as @a[tag=tb_ready] at @s unless entity @s[x=-4,y=105,z=-4,dx=8,dy=5,dz=8] run tp @s 0.5 106 0.5 0 0
execute unless loaded -37 25 -37 run return 0
execute unless loaded 37 25 37 run return 0
execute unless loaded -37 25 37 run return 0
execute unless loaded 37 25 -37 run return 0
execute unless block 0 24 0 minecraft:lava run return 0
execute if score period internal matches 0..1 if score #mcvr_return internal matches 1 run function tumble:stop
execute if score period internal matches 3 run return run function tumble:reset
execute if score period internal matches 2 run return run function tumble:results
execute if score period internal matches -1 run return run function tumble:lobby
execute as @a[tag=tb_alive] unless score @s tb_round = #round internal run tag @s remove tb_alive
execute as @a[tag=tb_alive,scores={tb_leave=1..}] run tag @s remove tb_alive
gamemode spectator @a[tag=!tb_alive,gamemode=!spectator]
execute if score period internal matches 0 run return run function tumble:countdown
execute if score period internal matches 1 run function tumble:play
