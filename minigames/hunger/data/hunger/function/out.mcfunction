tag @s remove hg_alive
gamemode spectator @s
tellraw @a [{"selector":"@s"},{"text":" was eliminated.","color":"gray"}]
