scoreboard players reset @s mh_deaths
execute if entity @s[team=mh_runner] if score mode global matches 0 run return run function manhunt:eliminate
execute if entity @s[team=mh_runner] if score mode global matches 2 run team join mh_hunter @s
scoreboard players set @s mcvr_wait 60
