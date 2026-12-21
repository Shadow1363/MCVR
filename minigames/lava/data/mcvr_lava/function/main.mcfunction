# Run as and at the riser. After tp the original command origin is stale.
execute unless score #tile internal matches 0..15 run scoreboard players set #tile internal 0
execute store result score riser_height internal run data get entity @s Pos[1]
scoreboard players operation riser_height internal -= 1 internal
execute if score riser_height internal < rise_height_limit global run function lavarising:system/riser/time
execute at @s run function mcvr_lava:tile
scoreboard players add #tile internal 1
execute if score #tile internal matches 16.. run scoreboard players reset #placing internal
return 1
