scoreboard players operation @s sw_play = kits global
clear @s
scoreboard players set @s sw_use 0
execute if score kits global matches 1 run item replace entity @s hotbar.0 with carrot_on_a_stick[item_model="minecraft:chest",custom_name="Kit Selector • Use to choose"]
execute if score kits global matches 0 run tellraw @s {"text":"Kits off","color":"yellow"}
execute if score kits global matches 2 run tellraw @s {"text":"Random kits","color":"yellow"}
