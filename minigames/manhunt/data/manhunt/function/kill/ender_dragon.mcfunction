advancement revoke @s only manhunt:ender_dragon
execute unless score period internal matches 1 run return 0
execute unless entity @s[tag=mh_playing] run return 0
execute if entity @s[team=mh_runner] run return run function manhunt:runners_win
execute if entity @s[team=mh_hunter] run function manhunt:hunters_win
