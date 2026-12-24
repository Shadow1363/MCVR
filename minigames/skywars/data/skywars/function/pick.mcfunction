execute if score @s sw_pick matches 1 run tellraw @s {"text": "Kit selected \u2022 Default", "color": "green"}
execute if score @s sw_pick matches 2 run tellraw @s {"text": "Kit selected \u2022 Rookie", "color": "green"}
execute if score @s sw_pick matches 3 run tellraw @s {"text": "Kit selected \u2022 Armorer", "color": "green"}
execute if score @s sw_pick matches 4 run tellraw @s {"text": "Kit selected \u2022 Armorsmith", "color": "green"}
execute if score @s sw_pick matches 5 run tellraw @s {"text": "Kit selected \u2022 Cactus", "color": "green"}
execute if score @s sw_pick matches 6 run tellraw @s {"text": "Kit selected \u2022 Disco", "color": "green"}
execute if score @s sw_pick matches 7 run tellraw @s {"text": "Kit selected \u2022 Enchanter", "color": "green"}
execute if score @s sw_pick matches 8 run tellraw @s {"text": "Kit selected \u2022 Pharaoh", "color": "green"}
execute if score @s sw_pick matches 9 run tellraw @s {"text": "Kit selected \u2022 Sloth", "color": "green"}
execute if score @s sw_pick matches 10 run tellraw @s {"text": "Kit selected \u2022 Knight", "color": "green"}
execute if score @s sw_pick matches 11 run tellraw @s {"text": "Kit selected \u2022 Hunter", "color": "green"}
execute if score @s sw_pick matches 12 run tellraw @s {"text": "Kit selected \u2022 Baseball Player", "color": "green"}
execute if score @s sw_pick matches 13 run tellraw @s {"text": "Kit selected \u2022 Farmer", "color": "green"}
execute if score @s sw_pick matches 14 run tellraw @s {"text": "Kit selected \u2022 Fisherman", "color": "green"}
execute if score @s sw_pick matches 15 run tellraw @s {"text": "Kit selected \u2022 Princess", "color": "green"}
execute if score @s sw_pick matches 16 run tellraw @s {"text": "Kit selected \u2022 Snowman", "color": "green"}
execute if score @s sw_pick matches 17 run tellraw @s {"text": "Kit selected \u2022 Magician", "color": "green"}
execute if score @s sw_pick matches 18 run tellraw @s {"text": "Kit selected \u2022 Grenade", "color": "green"}
execute if score @s sw_pick matches 19 run tellraw @s {"text": "Kit selected \u2022 Scout", "color": "green"}
execute if score @s sw_pick matches 20 run tellraw @s {"text": "Kit selected \u2022 Frog", "color": "green"}
execute if score @s sw_pick matches 21 run tellraw @s {"text": "Kit selected \u2022 Energix", "color": "green"}
execute if score @s sw_pick matches 22 run tellraw @s {"text": "Kit selected \u2022 Healer", "color": "green"}
execute if score @s sw_pick matches 23 run tellraw @s {"text": "Kit selected \u2022 Warlock", "color": "green"}
execute if score @s sw_pick matches 24 run tellraw @s {"text": "Kit selected \u2022 Batguy", "color": "green"}
execute if score @s sw_pick matches 25 run tellraw @s {"text": "Kit selected \u2022 Pig Rider", "color": "green"}
execute if score @s sw_pick matches 26 run tellraw @s {"text": "Kit selected \u2022 Ecologist", "color": "green"}
execute if score @s sw_pick matches 27 run tellraw @s {"text": "Kit selected \u2022 Speleologist", "color": "green"}
execute if score @s sw_pick matches 28 run tellraw @s {"text": "Kit selected \u2022 Engineer", "color": "green"}
execute if score @s sw_pick matches 29 run tellraw @s {"text": "Kit selected \u2022 Enderchest", "color": "green"}
execute if score @s sw_pick matches 30 run tellraw @s {"text": "Kit selected \u2022 Crossbow", "color": "green"}
execute if score @s sw_pick matches 31 run tellraw @s {"text": "Kit selected \u2022 TNT Trapper", "color": "green"}
execute if score @s sw_pick matches 32 run tellraw @s {"text": "Kit selected \u2022 Wind Charge", "color": "green"}
execute if score @s sw_pick matches 33 run tellraw @s {"text": "Kit selected \u2022 Shield", "color": "green"}
execute if score @s sw_pick matches 34 run tellraw @s {"text": "Kit selected \u2022 Spearman", "color": "green"}
execute if score @s sw_pick matches 35 run tellraw @s {"text": "Kit selected \u2022 Totem", "color": "green"}
execute if score @s sw_pick matches 1..35 run scoreboard players operation @s sw_kit = @s sw_pick
scoreboard players set @s sw_pick 0
