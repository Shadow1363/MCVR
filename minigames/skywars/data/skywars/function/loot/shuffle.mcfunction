data modify storage skywars:chest items set from block ~ ~ ~ Items
execute store result score #slot internal run random value 0..26
execute if score #slot internal matches 0 run function skywars:loot/scatter {s0:16,s1:23,s2:24,s3:10,s4:0,s5:11,s6:15,s7:22}
execute if score #slot internal matches 1 run function skywars:loot/scatter {s0:3,s1:17,s2:23,s3:15,s4:1,s5:4,s6:25,s7:20}
execute if score #slot internal matches 2 run function skywars:loot/scatter {s0:8,s1:11,s2:17,s3:25,s4:9,s5:16,s6:12,s7:7}
execute if score #slot internal matches 3 run function skywars:loot/scatter {s0:18,s1:4,s2:11,s3:12,s4:26,s5:3,s6:13,s7:2}
execute if score #slot internal matches 4 run function skywars:loot/scatter {s0:14,s1:16,s2:4,s3:13,s4:6,s5:8,s6:19,s7:24}
execute if score #slot internal matches 5 run function skywars:loot/scatter {s0:21,s1:3,s2:16,s3:19,s4:10,s5:18,s6:5,s7:23}
execute if score #slot internal matches 6 run function skywars:loot/scatter {s0:0,s1:8,s2:3,s3:5,s4:15,s5:14,s6:22,s7:17}
execute if score #slot internal matches 7 run function skywars:loot/scatter {s0:1,s1:18,s2:8,s3:22,s4:25,s5:21,s6:20,s7:11}
execute if score #slot internal matches 8 run function skywars:loot/scatter {s0:9,s1:14,s2:18,s3:20,s4:12,s5:0,s6:7,s7:4}
execute if score #slot internal matches 9 run function skywars:loot/scatter {s0:26,s1:21,s2:14,s3:7,s4:13,s5:1,s6:2,s7:16}
execute if score #slot internal matches 10 run function skywars:loot/scatter {s0:6,s1:0,s2:21,s3:2,s4:19,s5:9,s6:24,s7:3}
execute if score #slot internal matches 11 run function skywars:loot/scatter {s0:10,s1:1,s2:0,s3:24,s4:5,s5:26,s6:23,s7:8}
execute if score #slot internal matches 12 run function skywars:loot/scatter {s0:15,s1:9,s2:1,s3:23,s4:22,s5:6,s6:17,s7:18}
execute if score #slot internal matches 13 run function skywars:loot/scatter {s0:25,s1:26,s2:9,s3:17,s4:20,s5:10,s6:11,s7:14}
execute if score #slot internal matches 14 run function skywars:loot/scatter {s0:12,s1:6,s2:26,s3:11,s4:7,s5:15,s6:4,s7:21}
execute if score #slot internal matches 15 run function skywars:loot/scatter {s0:13,s1:10,s2:6,s3:4,s4:2,s5:25,s6:16,s7:0}
execute if score #slot internal matches 16 run function skywars:loot/scatter {s0:19,s1:15,s2:10,s3:16,s4:24,s5:12,s6:3,s7:1}
execute if score #slot internal matches 17 run function skywars:loot/scatter {s0:5,s1:25,s2:15,s3:3,s4:23,s5:13,s6:8,s7:9}
execute if score #slot internal matches 18 run function skywars:loot/scatter {s0:22,s1:12,s2:25,s3:8,s4:17,s5:19,s6:18,s7:26}
execute if score #slot internal matches 19 run function skywars:loot/scatter {s0:20,s1:13,s2:12,s3:18,s4:11,s5:5,s6:14,s7:6}
execute if score #slot internal matches 20 run function skywars:loot/scatter {s0:7,s1:19,s2:13,s3:14,s4:4,s5:22,s6:21,s7:10}
execute if score #slot internal matches 21 run function skywars:loot/scatter {s0:2,s1:5,s2:19,s3:21,s4:16,s5:20,s6:0,s7:15}
execute if score #slot internal matches 22 run function skywars:loot/scatter {s0:24,s1:22,s2:5,s3:0,s4:3,s5:7,s6:1,s7:25}
execute if score #slot internal matches 23 run function skywars:loot/scatter {s0:23,s1:20,s2:22,s3:1,s4:8,s5:2,s6:9,s7:12}
execute if score #slot internal matches 24 run function skywars:loot/scatter {s0:17,s1:7,s2:20,s3:9,s4:18,s5:24,s6:26,s7:13}
execute if score #slot internal matches 25 run function skywars:loot/scatter {s0:11,s1:2,s2:7,s3:26,s4:14,s5:23,s6:6,s7:19}
execute if score #slot internal matches 26 run function skywars:loot/scatter {s0:4,s1:24,s2:2,s3:6,s4:21,s5:17,s6:10,s7:5}
data modify block ~ ~ ~ Items set from storage skywars:chest items
data remove storage skywars:chest items
