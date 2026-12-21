$execute unless entity @a[team=mh_runner,tag=mh_playing,gamemode=survival,distance=0..,sort=nearest,limit=1] run return run item replace entity @s $(slot) with minecraft:compass[minecraft:custom_data={mh_tracker:1b},minecraft:enchantments={"minecraft:vanishing_curse":1},minecraft:custom_name="No runner here",minecraft:lodestone_tracker={tracked:false}]
$data modify storage manhunt:tracking target set value {slot:"$(slot)"}
execute as @a[team=mh_runner,tag=mh_playing,gamemode=survival,distance=0..,sort=nearest,limit=1] run function manhunt:compass/locate
function manhunt:compass/point with storage manhunt:tracking target
