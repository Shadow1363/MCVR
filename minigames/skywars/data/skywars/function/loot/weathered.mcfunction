data remove block ~ ~ ~ Items
execute if score pool global matches 0 run loot insert ~ ~ ~ loot skywars:weathered0
execute if score pool global matches 1 run loot insert ~ ~ ~ loot skywars:weathered1
function skywars:loot/shuffle
