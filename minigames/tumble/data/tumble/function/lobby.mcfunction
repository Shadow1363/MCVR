execute if entity @a[scores={setup=102}] run function tumble:start
scoreboard players reset @a setup
execute if score period internal matches -1 run scoreboard players enable @a setup
