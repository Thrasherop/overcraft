# General play, 0.3.178 (2026-12-24): sound balance and Overcraft sound settings (#217)

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [sounds](../../../sound/sounds.md) · [previous: 0.3.177](../genplay_0177/run.md)

Overwatch and Battle.net closed; one client, 1600x900, harness input (real mouse and keys not tried). Screenshots `run/screenshots/`.
Gains are read with `presstrace gains <id part>`: the gain each playing channel gets from `SoundEngine.calculateVolume`, after
`SoundEngineVolumeMixin`. Minecraft's own sliders are all at 100%. Nothing was listened to.

**The balance (`tour263`, Lúcio).**

| | before (0.3.177: no cut) | 0.3.178 |
|---|---|---|
| `lucio.song.heal` (own song) | 1.0 | 0.1778 (-15 dB) |
| `lucio.amp.fire` (his gun) | 1.0 | 1.0 |
| Lúcio's emote sounds (Smooth: s282d, s3732, s268c, s3f6b) | 1.0 | 0.5957 (-4.5 dB) |
| `lucio.emote.v54` (the emote's voice line) | 1.0 | 1.0 |

The "before" column is what the unchanged engine gives, not a run of 0.3.177. Mercy's blaster (`mercy.blaster.fire`, -8.5 dB in
the file) fired (ammo 21 -> 17), but its shots end before a query reaches them: not read.

**The SOUND tab, by clicks.** Esc (the Overwatch menu, `snd_menu`) -> OPTIONS (`snd_opts`) -> SOUND (`snd_tab`): five sliders at 100%
and MINECRAFT SOUNDS... While the song played:
- Music `<` x5: 50%, and the playing song 0.1778 -> 0.0889 at once. Saved in `config/overcraft-sounds.json`.
- All `<` x2: 80%. Song 0.0711, gun 0.8: Music touches the song only.
- RESTORE DEFAULTS: all 100, song 0.1778, gun 1.0 (`snd_defaults`).
- Hovering Music shows its line under the list (`snd_hover`).

**Minecraft mode.** G, Esc (`snd_pause`) -> Options... (`snd_mcopts`) -> Music & Sounds... The "Overcraft Sounds..." button
was first last in the list, below the fold (`snd_mcsound`, `snd_mcsound2`). It was moved under Master Volume (`snd_mcsound3`). It
opens the SOUND tab (`snd_from_mc`); Esc goes back to Minecraft's screen. Music set to 70% from there.

**Restart.** Client relaunched: the file still read music 70, and the song played at 0.1245 (0.1778 x 0.7). Hero mode
was off after the restart, so there was no song until G.

**New world `gp178` (flat, survival).**
- Join: the select (`gp178_join`). Mercy picked by clicks.
- Night fight as Lúcio (`gp170.sh lucio 25`): 18 -> 18, all six mobs dead (`gp170_lucio`). During it: song 0.1778, each shot 1.0.
- `/kill`: the death screen, Respawn. No select after a death (it opens on join only). H at the spawn opened it; Tracer picked by clicks.
- Esc, then SAVE AND LEAVE, then the world reopened: the select on join, Tracer kept. Jetpack Cat picked by clicks: box 0.60 x 0.95.
- Minecraft mode:
  - stone mined with a stone pickaxe, 2 cobblestone picked up;
  - planks placed (8 -> 7);
  - a crafting table placed and opened (CraftingScreen);
  - a chest placed and opened (ContainerScreen, `gp178_chest`).
- G back to hero mode as Cat.
- Log: the dev account's sign-in 401 only.

Harness traps:
- At a 60 degree look down, the block's spot overlaps the player and Minecraft won't place it. 35 degrees places it.
- The select screen does not open after a death.

**Not tried:**
- real mouse and keys;
- listening: the levels are checked as numbers, not by ear;
- a second player: the 3p cuts (Lúcio's songs others hear -31 dB, Jetpack Cat's -13.5 dB) not heard;
- a dedicated server: the cut is client-side only;
- the Voice lines and Emotes sliders moved (they share the code the Music one goes through);
- Kiriko and the match music, which have no data balance.
