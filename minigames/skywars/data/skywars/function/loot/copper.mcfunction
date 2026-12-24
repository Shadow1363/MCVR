data remove block ~ ~ ~ Items
execute if score pool global matches 0 run loot insert ~ ~ ~ loot skywars:copper0
execute if score pool global matches 1 run loot insert ~ ~ ~ loot skywars:copper1
function skywars:loot/shuffle
