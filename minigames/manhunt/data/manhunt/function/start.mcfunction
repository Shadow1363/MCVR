execute unless score period internal matches -1 run return 0
execute unless entity @a[team=mh_runner] run return run tellraw @a {"text":"Pick at least one runner with the rabbit foot.","color":"yellow"}
execute unless entity @a[team=mh_hunter] run return run tellraw @a {"text":"Pick at least one hunter with the sword.","color":"yellow"}
execute if entity @a[team=] run return run tellraw @a {"text":"Everyone must select a role.","color":"yellow"}
worldborder set 59999968
worldborder center 0 0
scoreboard players reset #arena internal
scoreboard players set period internal 1
scoreboard players set #second internal 20
scoreboard players operation #lead internal = lead global
scoreboard players operation #shield internal = shield global
scoreboard players reset @a mh_deaths
scoreboard players reset @a mcvr_wait
tag @a add mh_playing
clear @a minecraft:rabbit_foot
clear @a minecraft:iron_sword
effect clear @a minecraft:resistance
gamemode survival @a
execute as @a[team=mh_hunter] at @s run function manhunt:spawn/capture
execute if score boost global matches 1 run effect give @a[team=mh_runner] minecraft:jump_boost 15 1 true
execute if score boost global matches 1 run effect give @a[team=mh_runner] minecraft:speed 15 1 true
execute if score mode global matches 1 run tellraw @a {"text":"Team race! Both teams respawn. Land the final hit on the dragon.","color":"gold"}
execute unless score mode global matches 1 run tellraw @a {"text":"Runners: slay the dragon. Hunters: eliminate every runner.","color":"gold"}

execute as @a[team=mh_hunter] at @s run function manhunt:compass/give
