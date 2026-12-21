# Original time function still owns the height interval and timer reset.
tp ~ ~1 ~
scoreboard players set #tile internal 0
scoreboard players set #placing internal 1
execute if score sfx global matches 1.. as @a at @s run playsound block.lava.pop block @s
return 1
