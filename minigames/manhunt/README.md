# Manhunt

For Minecraft Java 26.3. Use a fresh survival world. The lobby replaces the first two hotbar slots. Hold the rabbit foot to run or the iron sword to hunt. Wait for everyone to select a role. Start with P1 holding D-pad Right in MCVR or use `/trigger setup set 101`. One player on each side is required.

* Classic gives runners one life. Slay the dragon before the hunters eliminate all runners. If hunters steal the dragon kill they win.
* Teams gives both sides unlimited respawns. The team credited with the dragon kill wins.
* Infection turns a dead runner into a hunter. Hunters always respawn.

Hunter freeze and protection are measured from the start. The optional runner speed and jump boost lasts 15 seconds. Normal keeps vanilla drops. Boosted adds a 50% chance of one bonus item per player kill. Guaranteed adds one every time. Rods apply to blazes and pearls to endermen. Piglin trades are unchanged. Players arriving after the start spectate.

Original MCVR data pack. GPL-3.0-or-later. See LICENSE.

## Lobby and tracking

A 16 × 16 border surrounds the first player's arrival point during role selection. A valid match start restores the normal world limits. Use a fresh generated world. In MCVR you can enter a seed before creation to replay the terrain.

Hunters receive a compass on match start and respawn. Every second it points at the nearest active runner in the hunter's dimension. It reads “No runner here” if there is no eligible target. The tracker can move between inventory slots, the hotbar and the offhand. Ordinary compasses stay unchanged.
