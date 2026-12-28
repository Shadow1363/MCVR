scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
scoreboard objectives add bw_use minecraft.used:minecraft.carrot_on_a_stick
scoreboard objectives add bw_dead deathCount
execute unless score pace global matches 1.. run scoreboard players set pace global 1
execute unless score respawn global matches 1.. run scoreboard players set respawn global 5
execute unless score income global matches 1.. run scoreboard players set income global 1
execute unless score dragons global matches 0..1 run scoreboard players set dragons global 1
execute unless score auto_tools global matches 0..1 run scoreboard players set auto_tools global 0
execute unless score period internal matches -1..3 run scoreboard players set period internal -1
scoreboard players set #bw_start internal 0
bossbar add bedwars:clock "BedWars"
bossbar set bedwars:clock visible false
difficulty normal
gamerule immediate_respawn true
gamerule respawn_radius 0
gamerule spawn_mobs false
gamerule mob_griefing false
gamerule tnt_explodes false
gamerule keep_inventory true
gamerule block_drops true
gamerule fire_spread_radius_around_player 0
gamerule advance_weather false
gamerule advance_time false
weather clear
time set noon
