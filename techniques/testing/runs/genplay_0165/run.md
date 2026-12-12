# General play, 2026-12-12 (0.3.165, b1464d80)

One dev client (go.sh, the RTX), the players' old pack (`run/mods/mystery-mod-assets.zip`), fresh worlds `gp165` (normal
terrain), `nohero165` and `nohero165b` (flat), survival, Normal. Screenshots `run/screenshots/gp165_*`. The night's own fixes
(0.3.162 to 0.3.165) were each played on their own: their commits say how.

**Input.** Real OS keys and clicks (`oc_scratch/osin.ps1`, `clickat.ps1`) worked while the game held the focus: W walked 3.5
blocks in 1 s, H opened the select, a click picked D.Va and Ready played her, G toggled, the death screen's Respawn. Then
Windows kept the focus with another app (ChatGPT in front, nobody at the PC) and refused to hand it over; I didn't work round
that. The rest went through the harness (`key`, `press`, `screenclick`), which can't mine (Minecraft continues an attack only
with the mouse grabbed) or move items in a container screen (its hovered slot follows the real cursor). The select screen
also ignored several real clicks while hovering the card; Respawn took the same click. Not explained; dev input picks fine.

- **On join:** the select screen (gp165_1). Esc: play as yourself. H anywhere with no hero: the select. **D.Va** picked with
  real clicks: her card 350 health + 325 armor (gp165_2), in at 54/54.
- **D.Va, G (#207's follow-up), real G:** mech hurt to 14.6/54, G four times: 14.6 each way; from the third press it rose
  (15.8, 20.2), the passive regeneration after 5 s unhurt.
- **Once, after Ready, the select stayed open** with D.Va picked ("Near your bed", Esc: keep hero). Not reproduced: the same
  path with real keys and with dev input closed it each time; G into hero mode with a click left on H opened nothing.
  Later (0.3.170): that subtitle is only on a select opened after the pick (`onJoin` false: H or the Overwatch menu's
  "change hero"; the join screen with a hero says "rejoin"), so something opened a second one. Not an H press carried across
  the switch to hero mode: Minecraft mode drains the hero keys' clicks each tick (`HeroControls.drainAll`), and a fresh world
  with no hero, the join select closed, H, D.Va, Ready closed it and nothing reopened. Still unexplained.
- **Deaths:** slain by slimes twice at night in the swamp spawn (once with the select open: it doesn't pause, as designed),
  by zombies as Junkrat (while I stood idle), by a husk as Torbjörn. Respawn: same hero, hero mode, full health.
- **Junkrat** (the select): two zombies and a skeleton at dusk, left button: all three dead in five volleys, 20 -> 8 health,
  ammo 5 -> 0 -> reloads, kill feed and "Eliminated Skeleton", ult 66% (gp165_9).
- **Torbjörn** (H mid-game, from Junkrat at 8: full 24 at the spawn): hammer out (2), swings and Quick Melee at a zombie and a
  husk: both dead, he died too. One zombie alone, measured (`run/mobhit.sh`): 3 a hit (2.44 while his armor lasted), about
  one a second: Minecraft's zombie on Normal, 300 HP lasts 8 hits.
- **Minecraft mode** (G as Torbjörn, his 24 health in 12 hearts): a chest placed and opened with the use key (gp165_13),
  the recipe toast. Mining and crafting: not done (input above).
- **Leave and rejoin:** Save and Quit to Title, open the world: the select offered ("Esc: keep yours"), Torbjörn kept, Minecraft
  mode kept, the chest there (gp165_16). Esc kept him.
- **Found:** D.Va's ";)" voice line had no id in the pack (its sound "dva/voiceline//0" doesn't load; the loadout listed it,
  silent): fixed in 0.3.166. "Near your bed" shows at the world spawn with no bed, where the rule counts the spawn as the bed.
- **Log:** no mod errors; the dev account's sign-in 401s only.
- **Not tried:** mining and crafting with the real mouse, a second player, the Nether, water, villagers or pets, a raid.
