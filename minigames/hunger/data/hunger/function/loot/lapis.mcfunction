data remove block ~ ~ ~ Items
execute if score pool global matches 0 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:legacy/lapis
execute if score pool global matches 0 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:legacy/lapis_bonus
execute if score pool global matches 1 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:modern/lapis
execute if score pool global matches 1 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:modern/lapis_bonus
execute if score pool global matches 2 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:buffed/lapis
execute if score pool global matches 2 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:buffed/lapis_bonus
function hunger:loot/shuffle
