scoreboard players set period internal 2
scoreboard players set #mcvr_return internal 0
scoreboard players set #stage internal -70
bossbar set tumble:clock visible false
tellraw @a {"text":"Round over! Returning to the Tumble lobby.","color":"gold"}
kill @e[type=marker,tag=tb_crack]
kill @e[type=snowball,x=-37,y=25,z=-37,dx=74,dy=60,dz=74]
gamemode spectator @a
