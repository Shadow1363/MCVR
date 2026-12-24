execute as @a[tag=sw_alive] at @s if entity @s[x=-60,y=44,z=-59,dx=120,dy=400,dz=120] run tp @s ~ 43 ~
execute as @a[tag=sw_alive] at @s unless entity @s[x=-60,y=-16,z=-59,dx=120,dy=60,dz=120] run kill @s
