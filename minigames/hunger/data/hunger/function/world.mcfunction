execute if score #arena internal matches 0 run function hunger:map/select
execute if score #arena internal matches 0 run return 0
execute if score #loaded internal matches 0 run function hunger:map/prepare
scoreboard players set #loaded internal 1
execute if score #ready internal matches 0 run function hunger:map/check
execute if score #ready internal matches 0 run scoreboard players add #load_wait internal 1
execute if score #load_wait internal matches 100 run tellraw @a {"text":"Waiting for arena chunks. Check the eight lit waxed bulbs and marked chests.","color":"yellow"}
execute if score #ready internal matches 0 run return 0
execute if score #load_wait internal matches 1.. run scoreboard players set #load_wait internal 0
execute if score #ready internal matches 1 run function hunger:prepare
execute if score period internal matches 0..1 if score #mcvr_return internal matches 1 run function hunger:stop
execute if score period internal matches 3 run return run function hunger:reset
execute if score period internal matches 2 run return run function hunger:results
execute if score period internal matches -1 run return run function hunger:lobby
execute as @a[tag=hg_alive] unless score @s hg_round = #round internal run tag @s remove hg_alive
tag @a[tag=hg_alive,scores={hg_leave=1..}] remove hg_alive
execute as @a[tag=hg_alive,scores={hg_dead=1..}] run function hunger:out
gamemode spectator @a[tag=!hg_alive,gamemode=!spectator]
execute store result score #left internal if entity @a[tag=hg_alive]
execute if score #left internal matches 0..1 run return run function hunger:win
execute if score teams global matches 1 unless entity @a[tag=hg_alive,team=hg_red] run return run function hunger:win
execute if score teams global matches 1 unless entity @a[tag=hg_alive,team=hg_blue] run return run function hunger:win
execute if score period internal matches 0 run return run function hunger:countdown
execute if score period internal matches 1 run function hunger:play
