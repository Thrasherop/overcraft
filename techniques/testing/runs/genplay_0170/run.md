# General play, 0.3.170 (2026-12-12): after the fire-rate work

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous: 0.3.165](../genplay_0165/run.md)

Main 0b7d0244 (0.3.170). Overwatch and Battle.net closed; one client (`run/go.sh`, the RTX, the players' pack in `run/mods`). A new
survival world `gp170_0444` (Normal), 1600x900, GUI scale 3. Input: harness (the game can't get focus with nobody at the desk; real mouse
and keys not tried). Since 0.3.165: the hero change wording (0.3.167), Torbjörn's hammer pace (0.3.168), every gun's rate in Kitsune
Rush (0.3.169), Brigitte's flail in it (0.3.170), Junkrat's frag timer. Screenshots `run/screenshots/gp170_*`.

- **Join:** the select on joining, no hero ("play as yourself"); Widowmaker picked with two clicks and Ready: hero mode, 225.
- **Night fights** (`gp170.sh <hero> <s>`: midnight, four zombies and two skeletons with their AI 8-14 m off, aim held on the nearest,
  left button held, strafing, a reload between): Widowmaker killed a zombie and three slimes from the swamp and was slain by a
  zombie (death screen, "Zombie > Kiriko" in the feed, her ult charged, `gp170_widowmaker`); Respawn clicked: Widowmaker, hero
  mode, 225/225. Sombra two zombies, 18 -> 9 health (`gp170_sombra`); Brigitte 20 -> 13.4; Torbjörn 24 -> 6.7; Tracer 14 -> 11.
  (One run had started with Sombra dead, killed by the mobs left after her fight: the script now clears them; done again.)
- **H near the spawn:** the select ("Near your bed or spawn"); D.Va picked: her mech, 54/54 (675).
- **Save and Leave** (the Overwatch menu) and back in: the select with D.Va kept ("Esc: keep yours", `gp170_rejoin`); Esc: D.Va,
  hero mode, the same health.
- **G, Minecraft mode:** Minecraft's HUD with her health in hearts, the "G: hero mode" hint; planks placed with the use key (8 -> 7,
  the block found beside her), a chest set down and opened (`gp170_chest`), food regeneration as Minecraft's. **G back:** the mech,
  638/675, what she had (not refilled: #207), `gp170_back`.
- **Logs:** no errors beyond the dev account's sign-in and the system report's Win32 call at start.
- **Not tried:** real mouse and keys, mining (a held attack needs a focused window), crafting (container screens follow the real
  cursor), the Nether, water, a second player (Kitsune Rush from one: [two_client_rush](../two_client_rush_2026-12-12/run.md)).
