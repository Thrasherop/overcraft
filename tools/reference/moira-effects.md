# Moira's ability effects in the game data

What Moira's effects are made of in real Overwatch, where the extracted files are, and how `MoiraFx` rebuilds each in Minecraft (#187;
no vanilla particles). Read 2026-11-29 from the archived offline build 154088. Overwatch and Battle.net were checked closed
(`Get-Process Overwatch, Battle.net`) before the TankLib run, and `owinit.py` refuses on its own; everything was read only, offline,
through TankLib/DataTool. Text only in the repo: masks and ramps stay in the owner's archive and reach the game through the local asset
pack. Format: [widowmaker-effects.md](widowmaker-effects.md) (copied from it); data map: [moira-map.md](moira-map.md); method:
`techniques/rendering/rendering.md` "Effects and glows", `techniques/game-data/reading_game_data.md`.

Confidence: **H** read in the data, **M** inferred, **L** guess. "Size" is the spawn size (a 1 m quad at size 0.5 is 0.5 m; a line's or
ribbon's is its width; a mesh's size scales its own extent). "Ours" marks what no data gives. `XXXX rN` = the colour LUT (last 4 hex digits
of `ramps\8...XXXX.json`) and its row. `uniform(a, b)` = a +- b (M). "hp" = hardpoint. **Not seen in the game yet**: everything below was
built and compiled, not played (no client was run for this pass).

## Files and scripts
- `E:\Overwatch Archive\research\moira\fx\Moira\<Ability>\` (`Grasp`, `Hands`, `Orb`, `Fade`, `Coalescence`): `textures\` (PNG, flipbook
  frames `_1.._n`), `ramps\` (float LUTs as JSON), `models\`, `manifest.json`.
- `research\moira\work_fx\`: `fx_cards_{grasp,orb,fade,coal}.txt` (one card per renderer) and their `_compact.txt` (what this note is
  written from), `fx_overview_log.txt` (one line per effect), `fx_summary2.txt|json`, `fx_meshes2.json`, `fx_effects\` (decoded),
  `fx_extract_log.txt`, `fx_palettes2.txt` (the `MOIRA_*` stops), `fx_sheets\moira_masks.png` (the candidate masks side by side).
- Scripts `research\moira\scripts\fx\`: Widowmaker's `fx_widow_*` copied as `fx_moira_*` (each header says so; `fx_moira_extract.py`
  holds her effect list with each one's graph node / entity slot; `fx_moira_pal.py`'s `PAL` is hers). Run: `fx_moira_extract.py`
  (kiriko-anim venv, `-I`); then under `py -I run.py`: `fx_moira_summary2.py`, `fx_moira_overview.py`, `fx_moira_card.py <ids>`,
  Torbjörn's `fx_torbjorn_cardsc.py` to compact, `fx_moira_pal.py`.
- Sources of the list: `work_kit\c_<graph>.txt` (0F76, 0F7C, 1007, 10E4, 10FF, 1100, 1101, 1102, 10B3, 101D, 101E: every effect node) and
  `work\ents_moira_out.txt` (the spray 1C70's `m_AED73588` = 1F43; the heal orb 1E60 `m_BF7914D4` = 1F91 and child 1B42 = 1F8E; the damage
  orb 1E61 `m_BF7914D4` = 1F92 and child 1E62 = 1F7C; her children 2001 at hp 000A = 2076, 201F at hp 000B = 208D). Clips not read.
- Counts: **82 effects extracted** (with the sub-effects 4054 / 4056 / 1902), 2 missing (6586 in 1101, 696C Phantom Step: not in the
  build). 44 draw something (counting material effects); the rest are sounds only (1F63 / 1FAE / 2068 / 19C2 / 201B / 201C / 6520, 1FCF / 1FD9 / 209E / 209F / 2066 /
  2043 / 5F9E / 5F99 / 653E / 65DE / 6C73 / 6AC8, 5F71, 1F30 / 1F8C / 1F8D / 1FD3 / 1FC6 / 1F42 / 2041 / 2050 / 5F7B-5F88) or empty (5882).

## Her look
- **Gold for healing, purple for damage; as her enemies see her, orange and red (H rows, M roles).** As Widowmaker's, most renderers are
  twins on one mask and size: the spray's puffs 2A24 r4 gold / 2571 r4 orange, its ribbon EE1C r5 / DBD3 r5, the beam's strands 01FA r4
  purple / E016 r4 red, the orbs' shells DE13 r8 gold / D5E0 r8 orange and C935 r8 purple / DF5D r8 red, Coalescence's ribbons D012 r5 /
  C915 r5 and CF0C r5 / A304 r5. The beam's wide ribbons (186B / 907F / F35E r5) have no twin: purple for all (H).
- **Her hands (H):** hp **000A** carries the damage beam (1F12, 0F76 #1424) and the purple hand glow 2076 (child 2001); hp **000B** the heal
  spray (1F0E, #1389), Coalescence (1F09) and the gold hand glow 208D (child 201F). Overwatch draws the heal from her left hand (M: so
  000B is her left). moira-map.md's "spray from hp 000A" is the projectile's volley node; its look is 1F0E at 000B.
- **Channel-shifted rows (M):** several "cyan" rows (12F4 r1, 8691 r1, 4BC2 r1: `#00FFFB` at the top) are LUTs with the colour in channels
  2-4, as Tracer's; read shifted they're her gold. Not used: each renderer has a plain twin row.
- **HDR peaks (H):** the spray 8-10x, the beam 10x, the tendrils 8-12x, Coalescence 15x, the orbs 1-2.5x, Fade's smoke 0.54x (dark).
- **First person vs third person:** no separate 1P effects found in the graphs (H for those listed). Ours: her held looks at half size in
  her own first person, from points low left / right of the view.

## Biotic Grasp, the heal spray (0F76; projectile 1C70, 20 /s at 40 m/s, 15 m)
| Part | Effect | Rebuilt |
|---|---|---|
| **Spray** | **1F0E** (0F76 #1389 at **hp 000B**, held while firing) H: puffs 1DFCA (32) x 1DFCB (32) x 2C98D **0.4-0.6 m at 35 m/s, 0.425 s, 50 /s** x 4 renderers (2A24 r4 gold / 2571 r4, C75 / C79; C77 / C81 alike); puffs **0.45 +- 0.15 m** 50 / 25 /s (91F7 r3 / 6ACC r5, C59 / C63); ribbons 1038 x 1344 **0.25 m, 40 m/s, 0.25 s, 100 /s** (EE1C r5 / DBD3 r5, C82 / C88) and 16E9D x 113BB 0.35 m (A87B / F820, C96 / C99); a ribbon 12201 x 19167 0.3 m at 1000 /s, 0.2 s (D6BA r4, C94); streaks **1 +- 0.5 m, stretch 1.5, 5-10 m/s, 0.1-0.15 s, 10 /s** (AAC7 r3, C61); sparks 1F35 0.025-0.075 m at 4-35 m/s (C53-C71: their rows read as parameters, L); a mesh 5668 1.25-1.75 m (C73 / C85 / C91); lights 1.5 m | `MoiraFx.spray`: puffs `brigitte_smoke#32` (= 1DFCB) 40 /s (ours), `MOIRA_SPRAY` / `_ENEMY`, alpha 0.6, cut at the first block (ours); the ribbons as 20 streaks a second (`spark#4`, `MOIRA_SPRAY_RIBBON` / `_ENEMY`, 0.25 m wide); the streaks (`spark#4`, `MOIRA_SPRAY_STREAK`) |
| **Hit** | **1F43** (1C70's `m_AED73588`, 0.33 s) H: a spark 1F35 **0.15-0.3 m, 3-4 m/s, 0.1-0.5 s** (2A15 r1 yellow, C5); a flare BCD 0.1-0.2 m at 1.7-3.1 m/s, 0.08-1.02 s (C7; 16C0 r0 a parameter row, L) | `"moira_spray_hit"`: the spark and `lucio_sparkle` (= BCD), `MOIRA_SPRAY_HIT` |
| **Heal over time** | **2074** (10B3 #170 on the ally, 3 s) H: rings 52E8 on 8C7 **2 m, 3 /s, 0.6 s, rising 0.56-0.78 m/s** (B498 r2 yellow, C10); swirls AFF x 1268 1.2-1.5 m (B6CA, C12); a sphere 85B 1-1.2 m (850A, C14); dots 126A **0.49-0.61 m, 20 /s, 0.62-1.3 s** (C16) | started / refreshed by `"moira_spray_hit"` (its entity): rings (`cat_halo_ring`) scaled to the creature's height, dots (`cat_heal_dot`) 8 /s, both `MOIRA_HOT`; the last 0.5 s fading (ours); not the swirls or sphere |
| On her | 1F63 / 1FAE / 201B / 201C / 6520 (sounds); 35AD (hp 000A, 2 s: purple wisps on meshes F106 / F158 / F0FD-F100, 0F76 #666 under the primary button: L the damage hand's idle look while spraying) | not drawn |
| Stadium / variants | **58C3** (1F0E's purple twin, gated by 2AF4.134), **6544 / 6546** (1F31 / 2061 twins under a combat-mod filter, #1421 / #1424), 2802 (0.5 s, a 16 m gold sphere 1385, hp 0079: L a screen flash), 3169 | not drawn |
| Energy empty | **nothing found** in 0F76's effect nodes (H for the ids listed): the HUD says it | not drawn |

## Biotic Grasp, the damage beam (0F76 secondary; 19.3 m lock)
| Part | Effect | Rebuilt |
|---|---|---|
| **At her hand** | **1F12** (hp **000A**, to the end point, 5 s held) H: wisps on meshes F146 / F147 **0.2 +- 0.05 and 0.5 +- 0.25 m, 3 /s, 0.75 s** (B409 r7 purple / 3981 r7 red, C32-C44); meshes F148 / F16F 0.25 / 0.75 m (9F43 / A8F0 / 12ED r7); lights 0.5 m; sub-effect 4054 (empty) | `MoiraFx.beam` each frame: `glow` sprites 6 /s at the posed 000A, `MOIRA_BEAM_HAND` / `_ENEMY` (ours: sprites, not the meshes) |
| **Beam** | **1F31** (to the target's hp 0001, 2 s held) H: ribbons 12201 x 19167 **0.5 / 0.75 / 0.5 m** (186B / 907F / F35E r5 purple, C58 / C60 / C62; no twin), strands **0.06 / 0.04 / 0.02 m** (01FA / 6294 / 12CD r4 purple; their twins E016 / 8378 / F321 r4 red, C72-C76); lights 2 m | bands `moira_beam_band` (= 12201 x 19167) from the hand to the target's chest, made once and stretched each frame (`Fx.attach`): the wide two at 0.35 alpha (ours), the three strands `MOIRA_BEAM_THIN`, red (`_ENEMY`) for her enemies |
| **The target's view** | **2061** (when the target is the local player, H): only the three red strands (E016 / 8378 / F321 r4) | the target sees the red strands only (ours: when the target is this player and she isn't) |
| **On the target** | 1F31 C40-C54: wisps on meshes F157 / F158 **1 m, 1-3 /s each, 0.2-1 s** (D86E r7 purple / 2F02 r8 red) H | `moira_orb_swirl` sprites 8 /s at its centre, sized to it (ours: sprites) |
| **End** | **208E** (beam end, hp 0001) H: sparks 1F6D 0.1-0.22 m stretched 2.7, 20 /s (A143 r0); a flash on CAE **0.32-0.79 m, 0.11-0.23 s** (18F8 r0 orange); sub-effect 1902 (sparks) | when `beam(moira, null)` lets go: the flash (`glow`, `MOIRA_BEAM_END`) and 3 streaks |
| Kill / others | 2068 (a kill), 19C2, 5882 (empty), 2B89 (1902 only) | not drawn |

## Biotic Orb (10E4 throw; orbs 1E60 heal / 1E61 damage, 20 m/s, 7 s; 1102 / 1101 per target)
| Part | Effect | Rebuilt |
|---|---|---|
| **In hand** | **1F6D** (hp 000B) / **1F6E** (hp 000A) while choosing (3 s held) H: 1F35 bits 0.05-0.1 m 10 /s, 507F shells 0.02-0.07 m, motes 53A9 / 801 0.05-0.1 m, a DBF glow 0.125 m; lights 0.5-0.6 m | not drawn (a few cm: the hands' own glows read the same) |
| **Heal orb** | **1F8E** (child 1B42, 3 s looped) H: a glow DBF **1.75 m** (5509 r4 gold / F48E r4, C51 / C59), shells 507F **0.5 m** (DE13 r8 / D5E0 r8, C35 / C37), cores 507F **0.3 m** (B9F9 r2 / 84B7 r2) and **1.0 m** (C43 / C49), motes 53A9 1 m 10 /s (6EDF r0 violet), streaks 1F35 **0.25-0.5 m, stretch 8, 1-2 m/s, 1-2.5 s, 18-25 /s** (8691 r1 shifted / 9765 r1), lights 2.5 m | `MoiraFx.orb` each frame: `mercy_glow` 1.75 m at 0.3 alpha pulsing (ours), the shell `moira_orb_swirl` (= 11949, the shell's mask) 0.5 m spinning, the core `glow_hot` 0.3 m, streaks 10 /s for 1 s (ours) |
| **Damage orb** | **1F7C** (child 1E62) H: shells 507F 0.5 m (C935 r8 purple / DF5D r8 red), cores 0.3 m (39DA r2 / 9829 r2) and 1.05 m, a glow DBF 1.75 m (4B89 r4 red; its twin 9FC0 has no colour row), smoke 801 1.5 +- 0.5 m (EE2B r0 pink), streaks (FCAF r1 purple / 8195 r1 red) | the same, `MOIRA_ORB_DMG*`; the glow in the core's purple (ours) |
| **Tendrils** | heal **1F8F** 0.2 m (2C94 r4 gold / 320E r4) + **1F90** 0.1 m (E305 / D223 r4), damage **1F7D** 0.4 m (4C6E r4 purple / CF5B r4) + **1F7E** 0.1 m (30FD / 4568 r4): ribbons 12201 x 19167 from the orb to each target (H) | bands `moira_beam_band` to each target the caller lists, `MOIRA_TENDRIL_HEAL` / `_DMG` (/ `_ENEMY`); the wide one at 0.6 alpha |
| **Bounce** | **1F91** (heal) / **1F92** (damage) (the orbs' `m_BF7914D4`, H): flashes DBF and quad **0.3-0.8 m, 0.2 s** (F19F r0 tint 15 / 12.2 / 0.43 gold; E751 r0 7.9 / 0.43 / 15 purple; 4668 r0 red), lights | a sharp turn of its path (dot < 0.3) draws `glow_hot` + `mercy_glow` 0.3-0.8 m, 0.2 s in the core's colour (ours: the client sees the bounce; `"moira_orb_bounce"` too) |
| Stadium | 5FB5 / 5FFD (9 m flash, 4-5 m hemispheres: under 0C07 / 29F4 .134 gates, beside a heal: a Stadium power, L), 610B / 6107, 658D, Ethical Nourishment 658E, Reversal 6C52 / 6C58 | not drawn |
| Expiry | nothing in 10FF / 1100 outside the gates (H): the orb's looks stop | its attached sprites fade when the renderer stops feeding them |

## Fade (0F7C; 0.75 s, unseen)
| Part | Effect | Rebuilt |
|---|---|---|
| **Start** | **1F19** (at hp 0001, +0.375 m, H): smoke 1001B x 10CA7 x 16E9D **5 m, 0.385 s** and **5 m, 0.2 s** (DDAD r7 / ACD9 r5 dark violet; F7C1 r7 / 86B5 r5 dark red); puffs 507F **1.5 m, 0.4-0.45 s**; 3 puffs 801 **2.25 +- 0.5 m, 0.3-0.6 s**; flashes **2.5 +- 1 m, 0.4-0.65 s** and 2.25 +- 1 m (5079 r1 / 9F04 r1 violet); **25 sparks 1F35 drawn in at 7-12 m/s, 0.15 +- 0.1 m, 0.2-0.25 s** (E0E7 r0, twice) | `"moira_fade_start"` / `MoiraFx.fadeStart`: the smokes blended (`moira_fade_smoke` = 1001B, `MOIRA_FADE_SMOKE` / `_ENEMY`) at half size (ours: 5 m swallowed the view), 2 flashes (`MOIRA_FADE_FLASH`), 25 sparks from 2 m out (`MOIRA_FADE_SPARK`) |
| During | **1F18** (7 s; motes 0.3-0.5 m, 10 /s for 58 % of it, 771F r0 dark gold; 300 /s specks; a 2 m purple quad) | not drawn (she's unseen: L whose view it is) |
| **End** | **1F1A** H: **40 streaks 1F35 out at 5-12 m/s, 0.25-0.35 m, stretch 8, 1-2.5 s** (6466 r1 lavender, twice); puffs 507F 1.5 m 0.5-0.75 s; 4 puffs 801 **2.25-2.75 m, 0.4-0.7 s**; a flash **1.5 +- 0.75 m, 1-1.25 s** (2243 r1) | `"moira_fade_end"` / `MoiraFx.fadeEnd`: 40 streaks slowed by drag (ours), 5 smokes at half size, the flash (`MOIRA_FADE_END_FLASH`) |
| End, after | **1FA2** (hp 01E8, 1 s): streaks 25 /s and 0.5 m puffs 10 /s; material effects | not drawn |
| Material | 207F (0.1 s), 1FA2 C18 / C21: her body's fade (H) | not drawn (the model's job) |

## Coalescence (1007; 8 s, 30 m)
| Part | Effect | Rebuilt |
|---|---|---|
| **Beam** | **1F09** (hp **000B**, 8 s held) H: ribbons 7F5 gold 16E9D x C495 **1.5 m** (D012 r5), 16E9D x 12201 **0.6 m** (0F01 r5), **1.2 m** x2 (B855 r5 gold / C915 r5 orange); purple 127C6 x 19167 **1.0 m** (CF0C r5), **0.8 m** (E5C4 r5 / A304 r5 orange-red), 7F5 0.5 m (9090 / 4616 r5); ribbons 99F 16E9D x 2C857 **0.6 m** x5 and 0.4 m (65C5 / 8047 / 3387 r5 purple, 86E6 / 61C3 r5 orange); lights 2 / 1.5 / 1.5 m | `MoiraFx.coalescence` each frame, from the posed 000B along her aim 30 m (cut at the first block, ours): gold `moira_coal_core` (= 16E9D x C495) 1.5 m at 0.35 and 1.2 m at 0.5 alpha, purple `moira_coal_band` (= 127C6 x 19167) 1.0 / 0.8 m, `moira_coal_streaks` (= 2C857) 0.6 m (ours flat bands) |
| **At her hand** | 1F09 H: glows 12A1D x 12737 on 566F x **15 = 0.84 m, 0.75 /s, 2 s** (F194 r6 / 813C r6 gold, C120 / C122); wisps on F1B6 / F1B5 **10 /s, 0.5 +- 0.25 s** (B3F2 r8 / 4957 r7 purple); streaks 5674 1-2.5 m stretch 6, 50 /s near its end (BEB8 r3 gold); shells 18982 0.5 m (289F / 6A3C r7); meshes F21F / F1E1 / F220 8 s | an attached `glow` 0.84 m (`MOIRA_COAL_GLOW`) and 10 sparks a second (`MOIRA_COAL_HAND`); on its first frame a 2.5 m flash (ours) |
| **Glow on her** | 1F30 (sounds), **6FBD** (hp 003D, 1 s: a mesh 13D4 1.2 m, 5345 r4 pink-violet), the 1F09 C87-C93 meshes at hp 0001 | not drawn (the model's emission; L: a body glow would need the model's renderer) |
| Variants | **5C5B** / **699F** (Destruction's Divide: 1F09's twins, 1007 #531 / #532) | not drawn (the perk's colours: one twin each, H; ours not split) |
| Targets / start / end | 101D / 101E (1F42 / 2041 / 2050: sounds), 1F8C / 1F8D / 1FD3 / 1FC6 (sounds) H | nothing |

## Where it hooks in
| Message / call | Draws |
|---|---|
| `MoiraFx.spray(moira, on)` (synced state) | 1F0E while on |
| `MoiraFx.beam(moira, target or null)` | 1F12 + 1F31 (2061 for the target) while set; 208E when let go |
| `MoiraFx.coalescence(moira, on)` | 1F09 while on |
| `MoiraFx.orb(orb, heal, targets, enemy)` (the orb's renderer, each frame) | 1F8E / 1F7C, the tendrils to the targets, 1F91 / 1F92 on a bounce |
| `"moira_spray_hit"` (at; entity: the ally) | 1F43; starts / refreshes 2074 on the ally for 3 s |
| `"moira_fade_start"` / `"moira_fade_end"` (at: her feet) | 1F19 / 1F1A |
| `"moira_orb_bounce"` (variant 0 heal / 1 damage) | 1F91 / 1F92 |
| `MoiraFx.posed(moira, points)` (HeroModelRenderer: `MoiraFx.POINTS` = hp 000A, 000B) | her hands as posed |
| `MoiraFx.frame()` (OvercraftClient, each frame) | the held looks, the heal over time, forgetting what's gone |

## Not found / not done
- **Not in the data (H for the ids listed):** an energy-empty look; an orb expiry outside Stadium's gates; Coalescence's start / end effects
  (the cast is sounds). 6586 and 696C (Phantom Step) are referenced but missing from the build.
- Twin roles (gold / purple hers, orange / red her enemies') are M throughout, as Widowmaker's.
- Not drawable: lights, material effects (207F, 1FA2, 3169), the meshes F146-F16F / F157 / F158 / F1B6 / 5668 / 507F (drawn as sprites).
- Ours: the spray's rate (40 /s of 100), its ribbons as streaks, its cut at walls; the beam's wide ribbons' alpha; Fade's smoke at half size;
  the bounce found by the client; the heal-over-time ring scaled to the creature; the hands' points when not posed (low left / right of
  the view, OW's left = heal, M); Coalescence's first-frame flash and wall cut.
- Not drawn yet: the hands' idle glows (2076 / 208D, a few cm), the orb-in-hand looks (1F6D / 1F6E), 35AD, 1F18, 1FA2, 6FBD.

## For the asset pack (sources: add `E:\Overwatch Archive\research\moira\fx`)
Added to `EFFECT_MASKS` (copied into `E:\claude\mods\overcraft\local-assets\pack` 2026-11-29 with `OC_ASSET_PACK` set to it and
`py tools/build_asset_pack.py effects --only moira_ "E:\Overwatch Archive\research\moira\fx"`: 4 masks + 3 products):
```
"moira_fade_smoke": ("Moira", "Fade", "00000001001B", 1),          # Fade's smoke / flash mask (1F19 / 1F1A)
"moira_orb_swirl": ("Moira", "Orb", "000000011949", 1),            # the orbs' shell mask on 507F (1F8E C35 / 1F7C C31), the beam's target wisps
"moira_coal_strands": ("Moira", "Coalescence", "0000000127C6", 1), # Coalescence's purple ribbon (1F09 C111)
"moira_coal_streaks": ("Moira", "Coalescence", "00000002C857", 1), # Coalescence's 99F ribbon (1F09 C65)
```
`PRODUCTS`: `"moira_beam_band": ("juno_cast_ribbon", "cat_glow_noise")` (12201 x 19167), `"moira_coal_band": ("moira_coal_strands",
"cat_glow_noise")` (127C6 x 19167), `"moira_coal_core": ("cat_cone_line", "juno_ray_ground")` (16E9D x C495). Reused (same ids already in
`EFFECT_MASKS`): `brigitte_smoke` 1DFCB (32), `spark` 1F35, `lucio_sparkle` BCD, `cat_halo_ring` 52E8, `cat_heal_dot` 126A, `glow` A7B6,
`glow_hot` FFC9, `mercy_glow` 242. Not needed: 1DFCA (the puffs' shape flipbook), 2C98D, FFC0 / 10009 / 10CA7 (flow maps), 1193A, 113BB,
2C510 / 37B9B / 2C659 / 2BE79 / 1298 (the meshes' masks).

Palettes (`MoiraPalettes`, stops t, r, g, b; from `fx_moira_pal.py`: black at 0, HDR rows hue-clamped, a near-white top dropped, falling
rows reversed; each line's source row and note is in `work_fx\fx_palettes2.txt` and the array's comment). Ours: `FADE_FLASH`,
`FADE_END_FLASH` and `FADE_STREAK` reversed by hand (they fall to black or blue at their top, read by age in the game, L).
