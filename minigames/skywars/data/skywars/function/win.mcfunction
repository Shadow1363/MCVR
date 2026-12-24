title @a times 3 55 10
execute unless entity @a[tag=sw_alive] run title @a title {"text":"Draw!","color":"yellow"}
execute if entity @a[tag=sw_alive] run title @a title [{"selector":"@a[tag=sw_alive,limit=1]"},{"text":" wins!","color":"gold"}]
function skywars:finish
