function skywars:map/limits
effect clear @a[tag=sw_falling,nbt={OnGround:1b}] resistance
tag @a[tag=sw_falling,nbt={OnGround:1b}] remove sw_falling
scoreboard players add #tick internal 1
execute if score #tick internal matches 20.. run function skywars:second
