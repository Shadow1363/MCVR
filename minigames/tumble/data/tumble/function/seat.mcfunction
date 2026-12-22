scoreboard players operation @s tb_round = #round internal
scoreboard players operation @s tb_seat = #seat internal
scoreboard players set @s tb_dead 0
scoreboard players set @s tb_leave 0
execute if score teams global matches 1 if score #side internal matches 0 run team join tb_red @s
execute if score teams global matches 1 if score #side internal matches 1 run team join tb_blue @s
scoreboard players add #seat internal 1
scoreboard players add #side internal 1
execute if score #side internal matches 2 run scoreboard players set #side internal 0
