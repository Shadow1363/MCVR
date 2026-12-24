scoreboard players set #tick internal 0
scoreboard players add #time internal 1
function skywars:bar
execute if score #time internal = grace global run gamerule pvp true
execute if score #time internal = grace global run tellraw @a {"text":"PvP enabled","color":"red"}
execute if score #time internal matches 60 as @a[tag=sw_alive,scores={sw_play=29}] run function skywars:map/bonus
execute if score #time internal = refill global run function skywars:map/refill
execute if score #time internal = refill global run tellraw @a {"text":"Remaining chests refilled!","color":"gold"}
execute if score #time internal = reveal global run function skywars:reveal
execute if score reveal global matches 1.. if score #time internal > reveal global as @a[tag=sw_alive] at @s run function skywars:track
execute if score #time internal matches 10 run give @a[tag=sw_alive,scores={sw_play=32}] wind_charge 1
execute if score #time internal matches 30 as @a[tag=sw_alive,scores={sw_play=35}] run attribute @s minecraft:max_health modifier remove skywars:totem
execute if score #time internal matches 30 run tellraw @a[tag=sw_alive,scores={sw_play=35}] {"text":"Max health restored • Heal with food or potions.","color":"green"}
