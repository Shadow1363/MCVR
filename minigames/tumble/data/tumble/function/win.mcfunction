title @a times 3 55 10
execute unless entity @a[tag=tb_alive] run title @a title {"text":"Draw!","color":"yellow"}
execute if score teams global matches 0 if entity @a[tag=tb_alive] run title @a title [{"selector":"@a[tag=tb_alive,limit=1]"},{"text":" wins!","color":"gold"}]
execute if score teams global matches 1 if entity @a[team=tb_red,tag=tb_alive] run title @a title {"text":"Red wins!","color":"red"}
execute if score teams global matches 1 if entity @a[team=tb_blue,tag=tb_alive] run title @a title {"text":"Blue wins!","color":"aqua"}
execute as @a at @s run playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 0.6
function tumble:finish
