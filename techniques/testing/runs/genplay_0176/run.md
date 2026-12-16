# General play, 0.3.176 (2026-12-15): the players' bug reports

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous: 0.3.173](../genplay_0173/run.md)

Overwatch and Battle.net closed; one client, 1600x900, harness input (real mouse and keys not tried). Screenshots `run/screenshots/`.

**#212, G near the ground (`tour263`, survival, no lag).** `run/catfall.sh 30 <stop>`: Jetpack Cat at 30 blocks, Crouch held down,
let go near the ground, hover, `fall_distance` read, G. `run/junofall.sh 30 5`: Juno, Jump held from 30, G on the way.

| | 0.3.175 | 0.3.176 |
|---|---|---|
| Cat at 5.1 / 3.5 / 2.1 up (2.4-5.1 after) | dead 3 of 3 (26.5-33.2 stored) | 14 of 16 from 5.1, 16 of 16 from 2.9 and 2.4 |
| Juno | dead 2 of 2 (25.4, 26.6 stored) | 18 of 18, 3 of 3 (0 stored) |
| Mercy, Jump held | 0 stored, alive | not rerun |
| Cat, G at 25 up / 7 up | - | dead / 12 of 16: real falls still count |

Traps: "key key.sneak" isn't hero mode's crouch ("key crouch" is), and letting go late lands her, which clears the fall.

**#213, the menu's pack check:** a dummy second pack in `run/overcraft/`, the Overwatch menu open 5 s: 1230 warnings before, 0 after;
its version line still shows (`menu_after`).

**New world `gp176_2245` (flat, survival):** join select, Jetpack Cat by clicks, 16/16. Night fights (`gp170.sh`): Cat 16 -> 16, Juno
18 -> 15, Kiriko 20 -> 16, Widowmaker 18 -> 8, Torbjörn 24 -> 21.6; all six mobs dead each time. /kill: death screen, Respawn:
Torbjörn 24/24. H at the spawn: Cat picked. Jump 4 s up to 23 blocks, Crouch down to 1.1, G: 16/16 (`gp176_g`). Save and Leave,
rejoin: the select, Esc keeps the hero. Minecraft mode: cobblestone placed (4 -> 3), chest opened; G back 200/200 (`gp176_back`).
F (interact) as Cat in hero mode opens a chest (Lifeline on or off) and a crafting table, and places no block (by design, 0.3.104).
Log: nothing but the dev account's sign-in.

**Not tried:** real mouse and keys, a dedicated server, lag, a second player, the End (where the report's death was).
