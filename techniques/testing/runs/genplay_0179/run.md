# General play, 0.3.179 (2026-12-30): the silent sounds and the new asset pack (#218)

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [sounds](../../../sound/sounds.md) · [the sound play](../soundfix_0179/run.md) ·
[previous: 0.3.178](../genplay_0178/run.md)

Overwatch and Battle.net closed; one client, 1600x900, harness input (real mouse and keys not tried). Which clips played was read from the
sound engine; nothing was listened to. `OC_ASSET_PACK` unset: the packs were in `run/mods/`, as a player has them.

**The packs.**
- The new pack as `overcraft-assets.zip` with an old `mystery-mod-assets.zip` (0.3.139) left beside it: the new one is used, the log says the
  other isn't. The menu reads 0.3.179 for both the mod and the assets (`gp179_menu`). No "Missing sound" lines.
- The old pack alone: it loads, and joining a world says in chat that it is from 0.3.139, 0.3.179 is needed, and to replace it.

**The sounds.** "Good job" from Kiriko, Lúcio, Jetpack Cat, Mercy, Lifeweaver and Ana: all spoke. D.Va lists 41 lines with ";)".

**New world `gp179` (flat, survival).**
- Join: the select (`gp179_join`). D.Va picked by clicks. Night fight (`gp170.sh dva 22`): 54 -> 54 health, all mobs dead (`gp170_dva`).
- `/kill` in the mech ejects the pilot; again: the death screen (`gp179_dead`), respawned as D.Va in her mech at full health.
- All 21 heroes in turn at a zombie 6 blocks off: each fires and uses both abilities, at their own health. No new errors.
- Esc, SAVE AND LEAVE, reopened: the select on join, the hero kept. Jetpack Cat picked by clicks; her "Good job" spoke.
- Minecraft mode: stone mined with a stone pickaxe (1 cobblestone), planks placed (8 -> 7), a crafting table and a chest placed and opened,
  each hotbar key 1 to 8 selects its slot. G back to hero mode.

**Harness trap:** `press` is for the keyboard only. `press key.mouse.left` (button 1) and `press key.mouse.right` (button 3) make Minecraft
register fake keyboard keys with the names of 1 and 3, and from then on `press key.keyboard.1` and `.3` do nothing in that client. It looked
like a broken hotbar; a fresh client was fine, and those two presses broke it again (slots 0 1 2 3, then 8 1 2 3, then 8 1 8 3). Use
`key attack` and `key use`. `press <key> tap` holds the key down: leave out the word for a tap.

**Not tried:** real mouse and keys, a second player, a dedicated server.
