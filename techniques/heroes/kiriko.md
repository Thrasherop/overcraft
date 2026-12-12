# Kiriko (hub)

Everything learned about Kiriko, by subject. She was the flagship: where the methods were learned. Up:
[Techniques](../README.md)

## Her notes
- **Emotes:** [kiriko_emotes](../emotes/kiriko_emotes.md): the spawn table, hardpoints, weapons' geosets, what was
  wrong at first and why.
- **Coat:** [kiriko_cloth](../animation/kiriko_cloth.md): Domino cloth driven by 38 hand-keyed coat bones.
- **Protection Suzu's cleanse:** [status_and_cleanse](../game-data/status_and_cleanse.md): 031A -> 180C, what each status does; played: [polish4](../testing/polish4.md). `Combat.cleanse`'s table is the list; **a new hero's debuff needs a row there** (Flashbang's hinder and Steel Trap's root were missed when Cassidy and Junkrat came after it: [suzu_cleanse](../testing/runs/suzu_cleanse/record.md)).
- **Reference research:** [kiriko-reference](../../tools/reference/kiriko-reference.md) (how she looks and plays),
  [kiriko-sounds](../../tools/reference/kiriko-sounds.md), [kiriko-voice](../../tools/reference/kiriko-voice.md),
  [kiriko-effects](../../tools/reference/kiriko-effects.md), [sounds-round8](../../tools/reference/sounds-round8.md),
  `tools/clipmaps/kiriko-research.md` (every clip mapped).
- **Numbers:** `KirikoStats` (each with its source), HANDOFF.md's owner's decisions.

## Facts that come up often
- **Model:** `Heroes/Kiriko/Skin/Overwatch/Overwatch/Models/00000000003A.118` (full id 0xe8800000000003a): 566 bones,
  278 of them `cloth_`.
- **Bones:** Weapon_L = `bone_002C` (her kunai hand), Weapon_R = `bone_004A` (her ofuda hand); the mover (root motion)
  is `bone_0001`.
- **Prop bones:** `bone_2BAF` and `bone_2BBE` (under Wrist_L), `bone_2BAE` (under Wrist_R).
- **Clips:** her full-body clips have 295-296 bones; `4/*` clips are additive.
- **Weapons as model pieces:** ofuda (geoset 1), Suzu (2), the three kunai (4), parked at her feet until a clip takes
  them. The Suzu is hidden except while she throws it.
- **The kunai's ammo comes back** at 65% of the reload (statescript 0x2171).
- **Her states, settled by Lúcio's data:** category 005 is her run (A8C7...), alias 0x006's 4-slot set (AFCB-AFD7)
  is a directional jump (unused so far: her jump is AA37), aliases 0x64-0x66 a knock-down (AF3C plays as her death).
  See [lucio](lucio.md).
- **Kitsune Rush's attack speed reaches a gun only if its wait carries the tick's fraction** (#211, 0.3.169-0.3.170): Widowmaker's
  hip fire, Sombra's and Tracer's guns and Brigitte's flail got nothing from it before. The rule:
  [minecraft_26](../minecraft/minecraft_26.md) (fire rates); checked with her real ult from a second client:
  [two_client_rush_2026-12-12](../testing/runs/two_client_rush_2026-12-12/run.md).

## Weapon parts, glows and aim (2026-11-04, #91, #95)
General: [weapon_parts](../animation/weapon_parts.md), [aim_sheets](../animation/aim_sheets.md), [glows](../rendering/rendering.md#glows-emission-from-the-data-2026-11-04-91). What a critic should check is there.
- **Her Suzu line (FC5) isn't the throw's:** it plays 0.5 s after a status tells her it was cleansed (1C7D -> 180C #88 sends 1955 -> 30D8 #93, #89), so a Suzu at a healthy ally or nobody is silent (#121, owner 2026-11-05: follow the data). [status_and_cleanse](../game-data/status_and_cleanse.md), [polish4](../testing/polish4.md).
