scoreboard players set #tick internal 0
execute if score seconds global matches 1.. if score #time internal matches 1.. run scoreboard players remove #time internal 1
execute if score seconds global matches 1.. if score #time internal matches 0 run function tumble:shrink
function tumble:clock
