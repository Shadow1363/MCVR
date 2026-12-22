tag @s remove tb_alive
clear @s
gamemode spectator @s
tp @s 0.5 73 0.5 0 70
tellraw @a [{"selector":"@s"},{"text":" fell out!","color":"gray"}]
