tag @s remove tb_hit
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.x double 0.0001 run data get entity @s Motion[0] 3333.33333
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.y double 0.0001 run data get entity @s Motion[1] 3333.33333
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.z double 0.0001 run data get entity @s Motion[2] 3333.33333
execute unless entity @s[tag=tb_hit] run function tumble:snow/sample with storage tumble:temp shot
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.x double 0.0001 run data get entity @s Motion[0] 6666.66667
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.y double 0.0001 run data get entity @s Motion[1] 6666.66667
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.z double 0.0001 run data get entity @s Motion[2] 6666.66667
execute unless entity @s[tag=tb_hit] run function tumble:snow/sample with storage tumble:temp shot
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.x double 0.0001 run data get entity @s Motion[0] 10000.00000
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.y double 0.0001 run data get entity @s Motion[1] 10000.00000
execute unless entity @s[tag=tb_hit] store result storage tumble:temp shot.z double 0.0001 run data get entity @s Motion[2] 10000.00000
execute unless entity @s[tag=tb_hit] run function tumble:snow/sample with storage tumble:temp shot
execute if entity @s[tag=tb_hit] run kill @s
