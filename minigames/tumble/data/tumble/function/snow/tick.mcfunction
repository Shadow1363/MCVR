execute as @a[tag=tb_alive] unless items entity @s hotbar.0 minecraft:snowball run item replace entity @s hotbar.0 with minecraft:snowball 16
execute as @e[type=snowball,x=-37,y=26,z=-37,dx=74,dy=40,dz=74] at @s run function tumble:snow/flight
