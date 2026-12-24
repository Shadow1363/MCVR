attribute @s minecraft:max_health modifier remove skywars:totem
tag @s remove sw_alive
tag @s remove sw_falling
tag @s add sw_hub
scoreboard players set @s sw_leave 0
scoreboard players set @s sw_use 0
scoreboard players set @s sw_pick 0
scoreboard players set @s sw_dead 0
execute unless score @s sw_kit matches 1..35 run scoreboard players set @s sw_kit 1
gamemode adventure @s
clear @s
effect clear @s
effect give @s resistance infinite 4 true
effect give @s fire_resistance infinite 0 true
effect give @s instant_health 1 6 true
effect give @s saturation 1 5 true
function skywars:map/hub
execute if score period internal matches 0..1 run item replace entity @s hotbar.0 with carrot_on_a_stick[item_model="minecraft:ender_eye",custom_name="Spectate • Sneak to return"]
execute if score period internal matches -1 run tellraw @s {"text":"Use the kit selector. P1 holds D-pad Right to start.","color":"aqua"}
scoreboard players set @s sw_play -1
