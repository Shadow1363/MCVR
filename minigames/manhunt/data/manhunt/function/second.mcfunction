scoreboard players set #second internal 20
execute if score #lead internal matches 1 run tellraw @a {"text":"Hunters released!","color":"red"}
execute if score #lead internal matches 1.. run scoreboard players remove #lead internal 1
execute if score #shield internal matches 1 run effect clear @a[tag=mh_playing] minecraft:resistance
execute if score #shield internal matches 1.. run scoreboard players remove #shield internal 1
execute as @a[team=mh_hunter,tag=mh_playing,gamemode=survival] at @s run function manhunt:compass/update
