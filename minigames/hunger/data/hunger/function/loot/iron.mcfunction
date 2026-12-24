data remove block ~ ~ ~ Items
execute if score pool global matches 0 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:legacy/iron
execute if score pool global matches 0 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:legacy/iron_bonus
execute if score pool global matches 1 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:modern/iron
execute if score pool global matches 1 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:modern/iron_bonus
execute if score pool global matches 2 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:buffed/iron
execute if score pool global matches 2 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:buffed/iron_bonus
function hunger:loot/shuffle
