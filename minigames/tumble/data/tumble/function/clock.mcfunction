bossbar set tumble:clock players @a
execute if score seconds global matches 0 run bossbar set tumble:clock name [{"text":"Tumble   •   "},{"score":{"name":"#left","objective":"internal"}}," left"]
execute if score seconds global matches 1.. if score #time internal matches 1.. run bossbar set tumble:clock name [{"text":"Tumble   •   "},{"score":{"name":"#time","objective":"internal"}}," s   •   ",{"score":{"name":"#left","objective":"internal"}}," left"]
execute if score seconds global matches 1.. store result bossbar tumble:clock value run scoreboard players get #time internal
