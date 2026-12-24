setblock ~ ~1 ~ chest[type=single] strict
execute if score @s sw_play matches 29 positioned ~ ~1 ~ run function skywars:loot/copper
execute if score @s sw_play matches 15 run item replace block ~ ~1 ~ container.0 with leather_helmet[dyed_color=16737996]
execute if score @s sw_play matches 15 run item replace block ~ ~1 ~ container.1 with leather_chestplate[dyed_color=16737996]
execute if score @s sw_play matches 15 run item replace block ~ ~1 ~ container.2 with leather_leggings[dyed_color=16737996]
execute if score @s sw_play matches 15 run item replace block ~ ~1 ~ container.3 with leather_boots[dyed_color=16737996]
tellraw @s {"text":"Your bonus chest is below your starting cage.","color":"gold"}
