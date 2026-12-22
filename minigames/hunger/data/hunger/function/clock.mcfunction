bossbar set hunger:clock players @a
execute if score #wave internal matches 0..2 store result bossbar hunger:clock value run scoreboard players get #time internal
execute if score #wave internal matches 3 store result bossbar hunger:clock value run scoreboard players get #left internal
execute if score #wave internal matches 0..1 run bossbar set hunger:clock name ["Next refill • ",{"score":{"name":"#time","objective":"internal"}},"s • ",{"score":{"name":"#left","objective":"internal"}}," left"]
execute if score #wave internal matches 2 run bossbar set hunger:clock name ["Final battle • ",{"score":{"name":"#time","objective":"internal"}},"s • ",{"score":{"name":"#left","objective":"internal"}}," left"]
execute if score #wave internal matches 3 run bossbar set hunger:clock name ["Sudden death • ",{"score":{"name":"#left","objective":"internal"}}," left"]
execute if score #shield internal matches 1.. run title @a actionbar ["PvP protection • ",{"score":{"name":"#shield","objective":"internal"}},"s"]
