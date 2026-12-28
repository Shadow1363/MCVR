# BedWars on Airshow

Use the MCVR Minigames screen to create Airshow. The pack supplies the lobby trigger and scoreboard settings. The matching Couchcraft server module runs the match, vendors, protected building and reset. Vanilla clients can use the shops. Installing the datapack alone will not run a match.

## Playing

- Join with 2–16 players, including up to four local players. Use one of eight wool icons to join a team. Your choice glints. Teams hold one or two players and can be uneven.
- Choose the preset in Minigame Settings before starting. P1 holds D-pad Right. Circle cancels the controller countdown. The command equivalent is `/trigger setup set 105`.
- Each spawn equips a shield in the offhand and selects the wooden sword in slot one.
- In Minigame Settings, **Auto Tools** starts players with a wooden pickaxe and axe. Standard leaves it off. Rush and Quick test turn it on. With it off, buy each starter tool separately for 10 iron. A purchased tool stays unlocked for the round.
- Skull messages show team-colored names and either the respawn time or final elimination. A thunder sound marks final eliminations. A full-screen title announces sudden death even with dragons disabled.
- Fireballs and Dream Defenders stack to 64. Dream Defenders have 40 HP. Each Dream Defender, Bed Bug and sudden-death dragon lasts up to two minutes of game time.
- Build between Y 50 and 101. Break the other teams' beds, then eliminate their surviving members. Disconnecting forfeits a seat for this round. Late joiners spectate.
- Facing the bed from the forge, use the left villager for items and the right villager for diamond upgrades. The first icon in each row labels its category. Buy tools in the shop because crafting is disabled. Wool, stained glass and terracotta match your team. Stained glass blocks blasts. Generator labels show the next drop or Full when capped. Axes and picks lose one upgrade on death down to wood. Purchased boots and leggings, shears and team upgrades persist through respawns. A diamond sword costs four emeralds.
- Dragons break through bridges and island terrain. The lobby, unbreakable blocks and blocks with stored data such as chests are protected. The game restores original terrain after the round or on normal world exit.
- A completed match returns to the same lobby. Use a fresh world after a crash or closing mid-round. The list of player-placed blocks is held in memory.

## Timing

Standard uses five-second respawns. Rush doubles the event clock and island income, with three-second respawns. Quick test advances events five times faster, doubles island income and disables dragons. Generator intervals are measured in game seconds independently of the event clock.

| Elapsed time | Event |
| --- | --- |
| 05:00 | Diamonds II |
| 11:00 | Emeralds II |
| 17:00 | Diamonds III |
| 23:00 | Emeralds III |
| 29:00 | All beds removed |
| 39:00 | Sudden death |
| 49:00 | Draw |

The [generator discussion](https://hypixel.net/threads/emerald-and-diamond-generators-speeds-depending-on-their-tier.4316840/) gives different estimates. This version uses 30/23/15 seconds for diamonds with a cap of four, and 60/45/30 seconds for emeralds with a cap of two.

## Local map build

The source save is separate from this code. From the MCVR root run `python3 minigames/tools/airshow.py "/path/to/Airshow" build-display` with nbtlib and numpy installed. The importer reads the original save, omits player and entity files, strips container inventories and writes the bundled map, preview and pinned metadata. This importer assumes Airshow geometry. Review map permissions before distributing a build.
