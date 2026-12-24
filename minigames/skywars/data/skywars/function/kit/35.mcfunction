item replace entity @s weapon.offhand with totem_of_undying
attribute @s minecraft:max_health modifier add skywars:totem -10 add_value
effect give @s instant_health 1 5 true
tellraw @s {"text":"Totem • Five hearts for 30 seconds","color":"gold"}
