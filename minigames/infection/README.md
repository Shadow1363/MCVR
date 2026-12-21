# Infection

Play in a halo-inspired Infection minigame for Minecraft. Gather resources for 8 minutes before one player is randomly infected. Their goal is to kill off and infect all the survivors in the game. If all the survivors are infected before the timer runs out, the infected team will win; otherwise, the survivors will win. Who will come out victorious?

MORE INFO AVAILABLE @ [PLEXION.DEV](https://l.plexion.dev/infection)

## Build

`zip -r Infection.zip data pack.mcmeta pack.png LICENSE README.md`

## MCVR adaptation · 2026-12-20

Based on [Shadow1363/infection](https://github.com/Shadow1363/infection/tree/df7bb1a6b2066fff2634eb4fac375a3c5f9c9a06) with original Plexion credits and GPLv3 license preserved. MCVR centers the border on a lobby player, adjusts time arguments for Minecraft 26.3 and updates lobby guidance. In Couch Co-op, P1 can hold D-pad Right to send the start trigger after a cancellable countdown.

MCVR round update (2026-12-21) adds immediate respawn, temporary spectator countdowns and a match-end notification for the Couch Co-op menu.

MCVR Test 86 records each player’s respawn position before spectator mode and returns them there after three seconds. The game manifest exposes lobby options and presets.
