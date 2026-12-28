execute unless score period internal matches -1 run return 0
execute if entity @a[scores={setup=105}] run function bedwars:start
scoreboard players reset @a setup
scoreboard players enable @a setup
