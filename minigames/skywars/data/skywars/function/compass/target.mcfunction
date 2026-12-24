$execute unless entity @a[tag=sw_alive,tag=!sw_me,gamemode=survival,distance=0..,sort=nearest,limit=1] run return run item replace entity @s $(slot) with minecraft:compass[minecraft:custom_data={sw_tracker:1b},minecraft:enchantments={"minecraft:vanishing_curse":1},minecraft:custom_name="No survivor here",minecraft:lodestone_tracker={tracked:false}]
$data modify storage skywars:tracking target set value {slot:"$(slot)"}
execute as @a[tag=sw_alive,tag=!sw_me,gamemode=survival,distance=0..,sort=nearest,limit=1] run function skywars:compass/locate
function skywars:compass/point with storage skywars:tracking target
