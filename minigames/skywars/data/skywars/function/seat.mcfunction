attribute @s minecraft:max_health modifier remove skywars:totem
tag @s remove sw_hub
tag @s add sw_alive
scoreboard players operation @s sw_round = #round internal
scoreboard players operation @s sw_seat = #seat internal
scoreboard players operation @s sw_seat *= #pads internal
scoreboard players operation @s sw_seat /= #count internal
scoreboard players operation @s sw_seat += #offset internal
scoreboard players operation @s sw_seat %= #pads internal
scoreboard players add #seat internal 1
scoreboard players set @s sw_dead 0
scoreboard players set @s sw_use 0
scoreboard players set @s sw_play 0
execute if score kits global matches 1 run scoreboard players operation @s sw_play = @s sw_kit
execute if score kits global matches 2 store result score @s sw_play run random value 1..35
clear @s
experience set @s 0 levels
experience set @s 0 points
effect clear @s
effect give @s saturation 1 5 true
effect give @s instant_health 1 5 true
function skywars:map/pads
