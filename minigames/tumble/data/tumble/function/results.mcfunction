scoreboard players add #stage internal 1
execute if score #stage internal matches 0 run function tumble:respawn
execute if score #stage internal matches 0..7 run function tumble:clear
execute if score #stage internal matches 12.. run function tumble:end
