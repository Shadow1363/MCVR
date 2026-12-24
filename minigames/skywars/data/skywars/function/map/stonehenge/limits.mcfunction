execute as @a[tag=sw_alive] at @s if entity @s[x=-73,y=45,z=-72,dx=162,dy=400,dz=162] run tp @s ~ 44 ~
execute as @a[tag=sw_alive] at @s unless entity @s[x=-73,y=-16,z=-72,dx=162,dy=61,dz=162] run kill @s
