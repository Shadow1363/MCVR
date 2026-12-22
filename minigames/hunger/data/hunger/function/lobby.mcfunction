tag @a[scores={hg_leave=1..}] remove hg_ready
execute as @a[tag=!hg_ready] run function hunger:join
execute as @a[tag=hg_ready] at @s run function hunger:map/rescue
execute if entity @a[scores={setup=103}] run function hunger:start
scoreboard players reset @a setup
execute if score period internal matches -1 run scoreboard players enable @a setup
