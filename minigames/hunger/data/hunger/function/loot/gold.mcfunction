data remove block ~ ~ ~ Items
execute if score pool global matches 0 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:legacy/gold
execute if score pool global matches 0 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:legacy/gold_bonus
execute if score pool global matches 1 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:modern/gold
execute if score pool global matches 1 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:modern/gold_bonus
execute if score pool global matches 2 if score #wave internal matches 0..1 run loot insert ~ ~ ~ loot hunger:buffed/gold
execute if score pool global matches 2 if score #wave internal matches 2 run loot insert ~ ~ ~ loot hunger:buffed/gold_bonus
function hunger:loot/shuffle
