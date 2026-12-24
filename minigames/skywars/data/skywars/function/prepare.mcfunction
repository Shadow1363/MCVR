scoreboard players set #verified internal 0
execute if score period internal matches -1 run function skywars:map/verify
execute if score period internal matches -1 unless score #verified internal matches 1 run return run function skywars:fail
difficulty normal
gamerule immediate_respawn true
gamerule respawn_radius 0
gamerule spawn_mobs false
gamerule mob_griefing true
gamerule tnt_explodes true
function skywars:map/stations
gamerule block_drops true
gamerule entity_drops true
gamerule keep_inventory false
gamerule fire_spread_radius_around_player 0
gamerule advance_weather false
gamerule advance_time false
gamerule show_advancement_messages false
weather clear
time set noon
gamerule pvp false
scoreboard players set #ready internal 2
execute unless score period internal matches -1 run function skywars:begin_reset
execute as @a run function skywars:join
