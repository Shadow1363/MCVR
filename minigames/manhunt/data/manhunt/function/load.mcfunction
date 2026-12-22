scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
scoreboard objectives add mh_deaths deathCount
scoreboard objectives add mcvr_wait dummy
team add mh_runner
team add mh_hunter
team modify mh_runner color aqua
team modify mh_hunter color red
team modify mh_runner friendlyFire false
team modify mh_hunter friendlyFire false
gamerule immediate_respawn true
execute unless score period internal matches -1..3 run function manhunt:defaults

scoreboard objectives add mcvr_x dummy
scoreboard objectives add mcvr_y dummy
scoreboard objectives add mcvr_z dummy
scoreboard objectives add mcvr_dim dummy
