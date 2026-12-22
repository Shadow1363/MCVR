scoreboard objectives add internal dummy
scoreboard objectives add global dummy
scoreboard objectives add setup trigger
scoreboard objectives add tb_dead deathCount
scoreboard objectives add tb_seat dummy
scoreboard objectives add tb_round dummy
scoreboard objectives add tb_age dummy
scoreboard objectives add tb_leave minecraft.custom:minecraft.leave_game
team add tb_red
team add tb_blue
team modify tb_red color red
team modify tb_blue color aqua
team modify tb_red friendlyFire false
team modify tb_blue friendlyFire false
bossbar add tumble:clock "Tumble"
execute unless score period internal matches -1..3 run function tumble:defaults
execute if score #loaded internal matches 1 run gamerule fire_spread_radius_around_player 0
execute if score #loaded internal matches 1 run difficulty peaceful
