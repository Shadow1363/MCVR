data remove block ~ ~ ~ Items
execute if score pool global matches 0 run loot insert ~ ~ ~ loot skywars:oxidized0
execute if score pool global matches 1 run loot insert ~ ~ ~ loot skywars:oxidized1
function skywars:loot/shuffle
