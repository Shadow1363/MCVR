execute as @a unless score @s sw_play = kits global run function skywars:selector
execute if score kits global matches 1 as @a unless items entity @s hotbar.* carrot_on_a_stick unless items entity @s inventory.* carrot_on_a_stick unless items entity @s weapon.offhand carrot_on_a_stick run item replace entity @s hotbar.0 with carrot_on_a_stick[item_model="minecraft:chest",custom_name="Kit Selector • Use to choose"]
execute if score kits global matches 1 as @a[scores={sw_pick=1..}] run function skywars:pick
execute if score kits global matches 1 run scoreboard players enable @a sw_pick
execute if entity @a[scores={setup=104}] run function skywars:start
scoreboard players reset @a setup
execute if score period internal matches -1 run scoreboard players enable @a setup
