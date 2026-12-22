difficulty peaceful
gamerule immediate_respawn true
gamerule respawn_radius 0
gamerule block_drops false
gamerule entity_drops false
gamerule spawn_mobs false
gamerule mob_griefing false
gamerule tnt_explodes false
gamerule fire_spread_radius_around_player 0
gamerule random_tick_speed 0
gamerule keep_inventory false
gamerule advance_weather false
gamerule advance_time false
gamerule show_advancement_messages false
weather clear
execute if score period internal matches -1 run gamerule pvp false
execute if score period internal matches -1 run function hunger:map/border
scoreboard players set #ready internal 2
