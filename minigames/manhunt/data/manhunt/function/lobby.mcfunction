execute unless score #arena internal matches 1 as @a[limit=1] at @s run function manhunt:arena
execute as @a[tag=!mh_joined] run function manhunt:join
execute as @a unless entity @s[team=mh_runner] if items entity @s weapon.mainhand minecraft:rabbit_foot run team join mh_runner @s
execute as @a unless entity @s[team=mh_hunter] if items entity @s weapon.mainhand minecraft:iron_sword run team join mh_hunter @s
title @a[team=mh_runner] actionbar {"text":"Runner · Rabbit foot     /     Sword to switch","color":"aqua"}
title @a[team=mh_hunter] actionbar {"text":"Hunter · Sword     /     Rabbit foot to switch","color":"red"}
effect give @a minecraft:resistance 2 4 true
execute if entity @a[scores={setup=101}] run function manhunt:start
scoreboard players reset @a setup
execute if score period internal matches -1 run scoreboard players enable @a setup
