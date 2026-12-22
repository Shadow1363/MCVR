scoreboard players set #tick internal 0
execute if score #shield internal matches 1.. run scoreboard players remove #shield internal 1
execute if score #shield internal matches 0 run function hunger:pvp
execute if score #time internal matches 1.. run scoreboard players remove #time internal 1
execute if score #time internal matches 0 if score #wave internal matches 0..2 run function hunger:next
execute if score #wave internal matches 2 if score #time internal matches 10 run tellraw @a {"text":"Final battle in 10 seconds. Returning to the lamps!","color":"red"}
function hunger:clock
