scoreboard players set period internal 1
scoreboard players set #tick internal 0
scoreboard players set #edge internal 38
scoreboard players operation #time internal = seconds global
execute if score seconds global matches 1.. store result bossbar tumble:clock max run scoreboard players get seconds global
execute if score mode global matches 0 run item replace entity @a[tag=tb_alive] hotbar.0 with minecraft:diamond_shovel[minecraft:unbreakable={},minecraft:can_break=[{blocks:"minecraft:snow_block"}],minecraft:enchantments={"minecraft:efficiency":5}]
execute if score mode global matches 1 run item replace entity @a[tag=tb_alive] hotbar.0 with minecraft:snowball 16
title @a title {"text":"GO!","color":"green","bold":true}
execute as @a at @s run playsound minecraft:block.note_block.pling master @s ~ ~ ~ 1 1.5
execute store result score #left internal if entity @a[tag=tb_alive]
function tumble:clock
