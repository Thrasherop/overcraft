# General play, 0.3.177 (2026-12-18): lava, F places, Cat's size

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous: 0.3.176](../genplay_0176/run.md)

Overwatch and Battle.net closed; one client, 1600x900, harness input (real mouse and keys not tried). Screenshots `run/screenshots/`.

**#214, hovering over lava (`tour263`, survival, peaceful).** `run/lavahover.sh <height> <s>`: a 9x9 lava pool two deep, Jetpack Cat
put over its middle, no keys, height and health every 0.25 s.

| | 0.3.176 | 0.3.177 |
|---|---|---|
| Cat 3 blocks over the lava top | dead in about 3 s, 3 of 3, never moved | 16/16, 0 lava hits |
| 2 / 1.5 blocks over | - | 16/16, 0 lava hits |
| 4 blocks over | 16/16 | - |
| flown across at 3 up (W 2.5 s) | - | 16/16, 0 lava hits |
| Crouch held down into it | - | dead in it: real lava still burns |

A trace in `Entity.lavaHurt` (removed) showed the server's player at y -60.1 with `deltaMovement` -3.14 inside `aiStep` →
`applyEffectsFromBlocks`, while `/data get` read -57: the server's own copy (see minecraft_26_4). Juno, Jump held 3 up: she hovers
down into it in 4 s and burns (a real touch: expected).

Juno's night fight (below) died twice on this build, so it was rerun with the server fix switched off and on (a temporary file
switch, removed): off died 2 of 3, on lived 3 of 3 (16 -> 18, 18 -> 16.6, 18 -> 18). Not from the fix: the fight is close for her.

**#215, F places.** As Cat in hero mode, slot 1: oak planks at a wall: placed. Lava bucket at a wall: nothing poured, bucket kept.
Planks held, F at a chest: the chest opens, nothing placed. In the new world, cobblestone placed by F. Traps: with her eye at 0.85 m
a 30 degree look down hits the ground before a chest 1.5 m off; Esc with no screen open opens the Overwatch menu and eats the keys.

**#216, Cat's size.** Box and the server's: STANDING 0.60 x 0.95, eye 0.85. W into a 1 x 1 hole in a wall: through (x 24.5 -> 34).
`cat_in_hole` (front, in the hole: she fills it, the jetpack's pods a little wider), `cat_in_hole_1p` (first person in it). G in the
hole: SWIMMING 0.6 x 0.6, back with G to 0.95; health 16 -> 15 each time before the pose fix and the per-side box map (a trace:
`inWall` 1.0 with the server's player STANDING 1.8 m), 16 -> 16 3 of 3 after. Sigma at a 1-wide doorway: stopped at x 19.3.

**New world `gp177_1834` (flat, survival):** the select on join, Jetpack Cat by clicks: 0.95 box. Night fights (`gp170.sh`): Cat
16 -> 16, all six mobs dead; Juno died twice (above), death screen, Respawn, the select. Sigma by clicks after respawn; H at the
spawn: Cat by clicks; Sigma stopped at a doorway, Cat through a 1 x 1 hole. Client restarted and the world rejoined (died before
leaving: the death screen, Respawn). Minecraft mode: stone mined with a pickaxe, planks placed (8 -> 7), a chest and a crafting table
opened (`gp177_craft`); G back to hero mode. Log: the dev account's sign-in and a swapchain line only.

**Not tried:** real mouse and keys, a dedicated server, lag, a second player, D.Va in a doorway, Cat's Lifeline or Catnapper through a
1 x 1 hole, Cat hit by another player's shots with the new shapes (PvP).
