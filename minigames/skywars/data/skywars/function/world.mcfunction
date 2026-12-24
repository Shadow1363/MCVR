execute if score #arena internal matches 0 run function skywars:locate
execute if score #arena internal matches 0 run return 0
execute if score #ready internal matches 0 run function skywars:map/check
execute if score #ready internal matches 1 run function skywars:prepare
execute unless score #ready internal matches 2 run return 0
execute as @a[scores={sw_leave=1..}] run function skywars:join
execute as @a[tag=!sw_alive,tag=!sw_hub] run function skywars:join
execute as @a[tag=sw_hub,gamemode=adventure] at @s run function skywars:map/guard
execute if score period internal matches -1 run return run function skywars:lobby
execute if score period internal matches 3 run return run function skywars:reset
execute if score period internal matches 4 run return 0
execute if score period internal matches 2 run return run function skywars:results
execute if score #mcvr_return internal matches 1 run return run function skywars:stop
execute as @a[tag=sw_alive] unless score @s sw_round = #round internal run function skywars:join
execute as @a[tag=sw_alive,scores={sw_dead=1..}] run function skywars:out
execute as @a[tag=sw_hub,gamemode=adventure] unless items entity @s hotbar.* carrot_on_a_stick unless items entity @s inventory.* carrot_on_a_stick unless items entity @s weapon.offhand carrot_on_a_stick run item replace entity @s hotbar.0 with carrot_on_a_stick[item_model="minecraft:ender_eye",custom_name="Spectate • Sneak to return"]
execute as @a[tag=sw_hub,scores={sw_use=1..}] run function skywars:watch
execute as @a[tag=sw_hub,gamemode=spectator,scores={sw_sneak=1..}] run function skywars:join
execute store result score #left internal if entity @a[tag=sw_alive]
execute if score #left internal matches 0..1 run return run function skywars:win
execute if score period internal matches 0 run return run function skywars:countdown
execute if score period internal matches 1 run function skywars:play
