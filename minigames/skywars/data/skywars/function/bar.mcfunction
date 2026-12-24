execute store result bossbar skywars:clock value run scoreboard players get #left internal
bossbar set skywars:clock name [{"text":"SkyWars   "},{"score":{"name":"#left","objective":"internal"}},{"text":" alive   •   "},{"score":{"name":"#time","objective":"internal"}},{"text":" s"}]
