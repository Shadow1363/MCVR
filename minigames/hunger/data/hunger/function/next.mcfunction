scoreboard players add #wave internal 1
execute if score #wave internal matches 3 run return run function hunger:final
function hunger:map/refill
execute as @a at @s run playsound minecraft:block.chest.open master @s ~ ~ ~ 1 1
execute if score #wave internal matches 1 run tellraw @a {"text":"Chests refilled!","color":"gold"}
execute if score #wave internal matches 2 run tellraw @a {"text":"Final refill • extra loot in every marked chest!","color":"gold"}
execute if score #wave internal matches 1 run scoreboard players operation #time internal = refill global
execute if score #wave internal matches 2 run scoreboard players operation #time internal = final global
execute if score #wave internal matches 2 store result bossbar hunger:clock max run scoreboard players get final global
