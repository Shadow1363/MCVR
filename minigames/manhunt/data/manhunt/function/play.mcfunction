gamemode spectator @a[tag=!mh_playing,gamemode=!spectator]
execute as @a[tag=mh_playing,scores={mh_deaths=1..}] run function manhunt:death
execute as @e[type=minecraft:player,scores={mcvr_wait=1..}] run function manhunt:mcvr_wait
execute unless score mode global matches 1 unless entity @a[team=mh_runner,tag=mh_playing] run return run function manhunt:hunters_win
execute if score #shield internal matches 1.. run effect give @a[tag=mh_playing] minecraft:resistance 1 4 true
execute if score #lead internal matches 1.. as @a[team=mh_hunter,gamemode=survival,tag=mh_playing] run function manhunt:spawn/return
execute if score #lead internal matches 1.. run title @a actionbar [{"text":"Hunters released in ","color":"gold"},{"score":{"name":"#lead","objective":"internal"}}]
scoreboard players remove #second internal 1
execute if score #second internal matches 0 run function manhunt:second
