execute as @a[tag=sw_alive] run function skywars:map/hold
title @a times 0 18 2
execute if score #stage internal matches 0 run title @a title "5"
execute if score #stage internal matches 20 run title @a title "4"
execute if score #stage internal matches 40 run title @a title "3"
execute if score #stage internal matches 60 run title @a title "2"
execute if score #stage internal matches 80 run title @a title "1"
scoreboard players add #stage internal 1
execute store result bossbar skywars:clock value run scoreboard players get #stage internal
execute if score #stage internal matches 100.. run function skywars:go
