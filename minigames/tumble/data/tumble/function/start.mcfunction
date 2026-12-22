execute unless score period internal matches -1 run return 0
execute unless block 0 105 0 minecraft:barrier run return 0
execute unless block 0 24 0 minecraft:lava run return 0
execute store result score #count internal if entity @a
execute unless score #count internal matches 2..16 run return run tellraw @a {"text":"Tumble needs 2 to 16 players.","color":"yellow"}
scoreboard players set period internal 0
scoreboard players set #mcvr_return internal 0
scoreboard players set #stage internal 0
scoreboard players set #seat internal 0
scoreboard players set #side internal 0
scoreboard players add #round internal 1
tag @a remove tb_ready
tag @a add tb_alive
clear @a
team leave @a
execute as @a[sort=random] run function tumble:seat
bossbar set tumble:clock color blue
bossbar set tumble:clock players @a
bossbar set tumble:clock visible true
bossbar set tumble:clock max 1
bossbar set tumble:clock value 1
bossbar set tumble:clock name "Building arena…"
