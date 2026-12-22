scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
scoreboard objectives add hg_dead deathCount
scoreboard objectives add hg_seat dummy
scoreboard objectives add hg_round dummy
scoreboard objectives add hg_leave minecraft.custom:minecraft.leave_game
team add hg_red
team add hg_blue
team modify hg_red color red
team modify hg_blue color aqua
team modify hg_red friendlyFire false
team modify hg_blue friendlyFire false
bossbar add hunger:clock "Hunger Games"
execute unless score period internal matches -1..3 run function hunger:defaults
scoreboard players set #ready internal 0
scoreboard players set #arena internal 0
scoreboard players set #loaded internal 0
