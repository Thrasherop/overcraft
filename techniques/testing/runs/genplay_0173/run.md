# General play, 0.3.173 (2026-12-12): after the review fixes

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous: 0.3.170](../genplay_0170/run.md)

Main 04856e3f (0.3.173). Overwatch and Battle.net closed; one client (`run/go.sh`), the players' pack. A new survival world
`gp173_0734` (Normal), 1600x900, GUI scale 3. Input: harness (nobody at the desk; real mouse and keys not tried). Since 0.3.170:
Juno's melee mid-volley and Torbjörn's rivets in Overload (0.3.171), Torbjörn's swaps shown (0.3.172), shots at no lag and Jetpack
Cat's 4.48 volleys a second, Lúcio's 0.935 s (0.3.173). Screenshots `run/screenshots/gp173_*`.

- **Join:** the select, no hero ("Esc: play as yourself"); Jetpack Cat by two clicks (her card: 200 health), in at 16/16, hero mode.
- **Night fights** (`run/gp170.sh <hero> 8`: four zombies and two skeletons, aim held, left button held, strafing): Jetpack Cat
  16 -> 13, Juno 18 -> 14, Lúcio 15.3 -> 11.3, Torbjörn 24 -> 17.2, Widowmaker 18 -> 10; all six mobs dead each time.
- **Death:** Widowmaker drowned at 8 health (the strafing had taken her into a lake): death screen "Kiriko drowned", the feed's skull
  > Kiriko, the ult charge kept on the HUD (`gp173_death`); Respawn clicked: Widowmaker, hero mode, 18/18. Underwater in hero mode
  the air bubbles show above the health bar (`gp173_underwater`, 6 of 10 after 7 s).
- **H near the spawn:** "Near your bed or spawn: pick a new hero, or Esc to keep yours" (`gp173_h`); Torbjörn by clicks: 24/24.
  At a zombie: hammer (2), fire held 1.3 s, melee, gun (1) and melee in one call, fire held 1 s: 5 shown, 5 answered, 1 unshown.
- **Save and Leave** from the Overwatch menu, back with `openworld`: the select with Torbjörn kept ("Esc: keep yours",
  `gp173_rejoin`); Esc: Torbjörn, hero mode, 24/24.
- **G, Minecraft mode:** Minecraft's HUD (hearts, food, hotbar, "G: hero mode"); cobblestone placed with the use key (4 -> 2, one on
  the other), a chest opened (`gp173_aim`; two misses first were mine: chests set from a stale position, in the lake); Esc there is
  Minecraft's Game Menu. **G back:** 300/300 (health and armor), the rivet gun 18/18 (`gp173_back`).
- **Logs:** only the dev account's sign-in and the system report's Win32 call at start.
- **Not tried:** real mouse and keys, mining and crafting (need the focused window), the Nether, a second player.
