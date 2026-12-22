execute unless score period internal matches -1 run return 0
execute store result score #count internal if entity @a
execute unless score #count internal matches 2..8 run return run tellraw @a {"text":"Hunger Games needs 2 to 8 players.","color":"yellow"}
scoreboard players set #ready internal 0
function hunger:map/check
execute unless score #ready internal matches 1 run tellraw @a {"text":"Check the arena lamps and marked chests.","color":"red"}
execute unless score #ready internal matches 1 run return run scoreboard players set #ready internal 2
scoreboard players set #ready internal 2
scoreboard players set period internal 0
scoreboard players set #mcvr_return internal 0
scoreboard players set #seat internal 0
scoreboard players set #side internal 0
scoreboard players set #stage internal 0
scoreboard players set #wave internal 0
scoreboard players add #round internal 1
tag @a remove hg_ready
tag @a add hg_alive
clear @a
team leave @a
gamemode adventure @a
gamerule pvp false
effect give @a minecraft:instant_health 1 5 true
effect give @a minecraft:resistance 4 4 true
execute as @a[sort=random] run function hunger:seat
function hunger:map/refill
execute as @a[tag=hg_alive] run function hunger:map/pads
bossbar set hunger:clock players @a
bossbar set hunger:clock visible true
bossbar set hunger:clock color yellow
bossbar set hunger:clock name "Get ready"
bossbar set hunger:clock max 1
bossbar set hunger:clock value 1
