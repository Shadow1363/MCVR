data remove block ~ ~ ~ Items
execute if score pool global matches 0 run loot insert ~ ~ ~ loot skywars:exposed0
execute if score pool global matches 1 run loot insert ~ ~ ~ loot skywars:exposed1
function skywars:loot/shuffle
