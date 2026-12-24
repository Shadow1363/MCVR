scoreboard players set #arena internal 0
execute if data storage mcvr:world config{id:"stonehenge"} run scoreboard players set #arena internal 1
execute if data storage mcvr:world config{id:"vahido"} run scoreboard players set #arena internal 2
execute unless data storage mcvr:world config.id run scoreboard players set #arena internal 1
