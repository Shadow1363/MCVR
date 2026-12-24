scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
scoreboard objectives add sw_pick trigger
scoreboard objectives add sw_kit dummy
scoreboard objectives add sw_play dummy
scoreboard objectives add sw_seat dummy
scoreboard objectives add sw_round dummy
scoreboard objectives add sw_dead deathCount
scoreboard objectives add sw_leave minecraft.custom:minecraft.leave_game
scoreboard objectives add sw_use minecraft.used:minecraft.carrot_on_a_stick
scoreboard objectives add sw_sneak minecraft.custom:minecraft.sneak_time
bossbar add skywars:clock "SkyWars Solo"
execute unless score period internal matches -1..4 run function skywars:defaults
scoreboard players set #ready internal 0
scoreboard players set #arena internal 0
tag @a remove sw_hub
