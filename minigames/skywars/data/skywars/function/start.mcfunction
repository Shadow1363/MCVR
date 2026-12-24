execute unless score period internal matches -1 run return 0
execute unless score #ready internal matches 2 run return 0
execute store result score #count internal if entity @a
execute unless score #count internal matches 2.. run return run tellraw @a {"text":"SkyWars needs at least two players.","color":"yellow"}
execute if score #count internal > #pads internal run return run tellraw @a {"text":"Too many players for this map.","color":"red"}
scoreboard players set period internal 0
scoreboard players set #mcvr_return internal 0
scoreboard players set #seat internal 0
scoreboard players set #stage internal 0
scoreboard players set #time internal 0
scoreboard players set #tick internal 0
scoreboard players add #round internal 1
function skywars:map/rotate
function skywars:map/cages
function skywars:map/refill
kill @e[type=item]
execute as @a[sort=random] run function skywars:seat
bossbar set skywars:clock players @a
bossbar set skywars:clock visible true
bossbar set skywars:clock color yellow
bossbar set skywars:clock name "Get ready"
bossbar set skywars:clock max 100
bossbar set skywars:clock value 100
