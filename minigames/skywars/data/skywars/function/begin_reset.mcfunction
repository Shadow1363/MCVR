scoreboard players set period internal 3
scoreboard players set #mcvr_return internal 1
scoreboard players set #step internal 0
gamerule pvp false
gamerule block_drops false
gamerule entity_drops false
gamerule tnt_explodes false
kill @e[type=!player]
execute as @a run function skywars:join
tellraw @a {"text":"Restoring the arena. Choose your next kit.","color":"aqua"}
