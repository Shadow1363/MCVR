effect give @a[tag=sw_alive] glowing infinite 0 true
execute as @a[tag=sw_alive] at @s run function skywars:track
tellraw @a {"text":"Survivors revealed!","color":"gold"}
