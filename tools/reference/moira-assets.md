# Moira: asset and data stage (build 154088, 2026-11-29, #187)

Ids and names only; nothing extracted is in git. Research and scripts: `E:\Overwatch Archive\research\moira\` (`ascripts\` this
stage's scripts, Widowmaker's retargeted, the clip-map writer `clipmaps_moira.py`; `work_assets\`, `resolved\`, `dump_anim\` its
outputs; `export\` the Blender exports). The kit pass (`work\`, `work_kit\`, [moira-map](moira-map.md)) is a separate agent's; this
stage only read its decompiles.

## Names the code uses

### Models (`hero_models/<name>.glb` in the local pack)
| name | model (skin / base) | entity | where it hangs |
|---|---|---|---|
| `moira` | ED5A / 53AD, look 6EA3 | hero 1C46 (Gameplay3P), set 075B | mover 2.0 m, radius 0.5, crouch 1.25 |
| `moira_1p` | ED5B / 53AE, look 6EA4 | 1C47 (Gameplay1P), set 075C | 1P fields 60 / 1.7 / 1.1 / 0.6 (m_4B75D84E / m_E29993A5 / m_816B830F / m_CF5055F1) |
| `moira_clips`, `moira_intro_clips` | clips only, merged into `moira` | | |

No weapon model: her hands are the weapon. Entity 1C46's children are the hand glows 2001 (effect 2076) on hardpoint 000A and 201F
(effect 208D) on 000B, plus 2D33 and 130D (effects), no model. **The Biotic Orbs have no model**: 1E60 (heal, visual effect 1F91,
child 1B42 effect 1F8E) and 1E61 (damage, visual 1F92, child 1E62 effect 1F7C) are projectile-visual effects with no model, look or
set; the spray's projectile 1C70 is visual 1F43 only. So there is no `projectile_moira_*` model: the orbs and the spray are the
effects agent's (moira-effects.md). The showcase entity's props 493E (on 000B) / 493F (on 000A) are not exported.

### Hardpoints (where things leave her)
Her models' hardpoint tables (`research\moira\ascripts\hp_moira.py`, the .owmdl empties; offsets in the bone's own frame): on both
ED5A and ED5B **000A = `Weapon_R`** and **000B = `Weapon_L`**, at the bone with no offset; 0001 = `Spine_3` (+0.086 up 3P, +0.123 1P,
the beam's target point on others); 0005 (1P only) = `Camera` (0.091, -0.100, 0.591). What the graphs hang on them (0F76 unless
named; H):
- **Heal spray**: the volley's muzzle (the gameplay origin of the 1C70 projectiles) is **000A** (#166 / #1433 `m_muzzles[0]`); its
  visual, effect **1F0E**, is played on **000B** (#169 / #1389), with 1F63 on her (#168). So the spray *looks* to leave her left hand
  (Weapon_L) while its projectiles start at 000A: H both, which the effect follows M.
- **Damage beam**: effect **1F12** from **000A** (Weapon_R, #279 `m_F745334E`) to the end point; 1F31 to the target's hp 0001.
- **Biotic Orb**: thrown from **000B** (Weapon_L, the map's 10E4); hand effects 1F6D on 000B, 1F6E on 000A.
- **Coalescence**: beam effect 1F09 from **000B** (Weapon_L).
- Hand glows: child 2001 (effect 2076) on 000A, 201F (effect 208D) on 000B (entity 1C46).
- Note (the brief guessed the other way): by the data the beam leaves the right hand (000A) and the spray's visual the left (000B).

### Clip names (tools/clipmaps)
- **3P `moira.txt`** (288 clips): `idle` (alias 1 dfB7 default), `idle_cat68`, `add_idle`; `run` + `run_forward_right`,
  `strafe_right`, `run_back_right`, `run_back`, `run_back_left`, `strafe_left`, `run_forward_left` (alias 5) and their `add_` layers,
  `move_tr04` / `_tr40` / `_tr26` / `_tr62` (the 8-way's turn steps), `add_move_end`; `jump`, `jump_apex`, `fall` (alias 6 sel[1],
  no direction) + `add_jump`, `add_land` (onFinished) and the 8-way jump `jump_takeoff_forward` / `jump_takeoff_<dir>`,
  `jump_apex_forward` / `_<dir>`, `jump_fall_forward` / `_<dir>`, `add_land_2` ... `_9`; `crouch` (alias 56), `crouch_cat68`,
  `crouch_walk` + 8 directions (alias 55: hers binds clips); the in-place turn `base_se1_se1_se1_s0` ... `_s3`.
  - **Heal spray (LMB, alias 04DC)**: `spray_start` (dfC4 cat6E, 0.6 s, 0F76 #298), `spray` (the held loop, 1 s, #356), `spray_end`
    (cat82, 0.33 s, #455), each with `_down` / `_up` (the 1D aim points -1 / +1, sign L); `add_spray` and `add_spray_f/_r/_b/_l`
    (the +add(df1A) move layer). Full-body poses, not layers over a gun.
  - **Damage beam (RMB, alias 047D)**: `beam_start` (0.67 s, #367), `beam` (sm[0], the held loop, 1 s, #366), `beam_2` (sm[1], L:
    locked on or not), `beam_transition` (tr[1>0], 1.47 s), `beam_end` (0.33 s, #462), each with `_down` / `_up`; `add_beam`,
    `add_beam_f/_r/_b/_l`.
  - **Biotic Orb (E)**: choose = `orb_choose` (alias 0507 standing, 0.47 s; `orb_choose_move` moving) together with `orb_choose_2`
    (0508, 0.4 s; `orb_choose_2_move`) (10E4 #181 / #202 start each other); `orb_hold` (0509, the choosing loop 1.17 s) and
    `orb_hold_run` + 8 directions moving; throw `orb_throw_heal` (0505, 1 s clip, 0.4 s state, 2D aim centre; `_f` `_lf` `_rf` `_l`
    `_r` `_b` `_lb` `_rb` the aim points) + `add_orb_throw_heal`, `orb_throw_damage` (0504) likewise + `add_orb_throw_damage`.
  - **Fade (Shift)**: `fade_start` (050A, 0.23 s; `fade_start_2` its one other 2D point), `add_fade_end` (050B, 0.13 s,
    additive). The fade itself (alias 000E) has no 3P clip: she is hidden.
  - **Coalescence (Q)**: `ult_cast` (0522, 0.93 s, 1007 #180; `_down` / `_up`) + `add_ult_cast`; held (alias 0175, #286): `ult_hold`
    (base tree +ovr dfE5 cat8D sm[1], 0.67 s, the loop), `ult_hold_start`, and her locomotion while it runs `ult_move` (2D centre)
    / `ult_move_f`, `_rf`, `_r`, `_rb`, `_b`, `_lb`, `_l`, `_lf` (alias 86, 0.17 s poses) with `add_ult_move_*` (1.33 s); the ult
    jump `ult_jump_se0_s0_...` (alias 1DA, 4-slot by direction) and `add_ult_land*`; `ult_end` (alias 1B9, 1007 #435, L) +
    `add_ult_end`. Alias 0521 (the 0.8 s start) has no 3P clip.
  - `melee`, `melee_down`, `melee_up` (alias D) + `add_melee_end`; `hello` + `add_hello_add`; `stun`, `knockdown_start`,
    `knockdown`, `knockdown_end`, the shared `knockdown_shared*`, `pulled*`. No reload: she has none.
  - Not extracted under ED5A: the select clips C1E4 / C1E5 (the hero file's alias 477, set 0F14), the intro set 4304's clips.
- **1P `moira_1p.txt`** (122 clips): `idle`, `run`, `crouch`, `crouch_walk`, `jump`, `fall` (alias DF sel[0]; `jump_2` / `fall_2`
  sel[1], L which), `add_idle`; with the orb in hand (dfE5 cat21D, 10E4 #177): `orb_idle`, `orb_run`, `orb_crouch`,
  `orb_crouch_walk`, `orb_jump`, `orb_fall`, `add_orb_idle`; in Coalescence (dfE5 cat8D): `ult_idle`, `ult_jump`, `ult_fall`,
  `add_ult` (7.97 s: the 8 s ult), `add_ult_2`.
  - Spray: `spray` (standing), `spray_run`, `spray_jump`, `spray_fall`; layers `add_spray_start` (0.83 s; after a spray or
    default), `add_spray_start_after_beam` (df583 cat1A5, which 0F76 #384 sets as the beam ends), `add_spray_loop` (2.33 s),
    `add_spray_end` / `_2` (0.4 s).
  - Beam: `beam`, `beam_run`, `beam_jump`, `beam_fall`; layers `add_beam_start` (L), `add_beam_loop` (2.33 s),
    `add_beam_loop_se1_*` (the seq steps), `add_beam_end` / `_2`.
  - Orb: `orb_choose` (0507, 0.7 s), `orb_choose_2` / `orb_choose_2b` (0508 sel[0] / sel[1]), `orb_throw_heal` / `_2` (0505),
    `orb_throw_damage` / `_2` (0504) (sel[0] / sel[1]: L which).
  - `fade` (alias E, 0.27 s) + `add_fade_end` (its onFinished); `ult_cast` (0522, 0.5 s), `ult_start` (0521, 0.77 s); `melee`,
    `melee_2`, `melee_3`, `melee_4` (alias D's random picks) + `add_melee`; `hello` + `add_hello_add`; `stun`, `add_knockdown*`,
    `add_sway*`, `add_layer_140_*` (the shared 1P layer).
- **Emotes `moira_clips.txt`** (`--emotes`, `emote_<slug>_<n>`, 14 emotes) and the Heroic intro `moira_intro_clips.txt`:
  `potg_intro`, `potg_intro_2`, `_3`, `_4` in the showcase set 0C95's order (B6CB, BCAD, BCAE, BCAF).

### Emote data
`src/main/resources/assets/overcraft/emotes/moira.json` (14 emotes: Made My Night, Listen Up, Mic Drop, Salty, Dance, Boo, At your
service, Come here, Facepalm, Give and Take, Heroic, How amusing, Waiting, Rope Pull), written by tools/emote_data.py through
`research\moira\ascripts\emote_data_noblender.py` (log `work_assets\emote_data_log.txt`). No weapon to stow (`moira` is in
emote_data's NO_PIECES: her hands are the weapon). One prop: the shared mic **1A146** in Mic Drop (`emote_mic_drop_1`, on 000B =
Weapon_L, 0 to 0.933 s, no clip of its own; `prop_1a146.glb` already in the pack). Hardpoint table in the json: 000B only (the one
an emote uses). Contact check (tools/emote_contacts.py, `--knuckles=IndexFinger_1_L,PinkyFinger_1_L`, on `moira_clips.glb`): the
mic's +Y lies 7 degrees off her left knuckle line through its window (0-0.93 s; 14 at 1.07 s, after it), so it sits across her
fist as Sojourn's does (12): the data's 000B with no offset holds.

### How the pack got them (2026-11-29)
`research\moira\ascripts\`: `crawl_ashe.py` (hero 01A2.075, FOLLOW 003,020,021,075 -> `dump_anim`), `resolve_ashe.py` /
`flatten_ashe.py` (sets 075B, 075C, 07A5, 07EF, 07FF, 0C95, 0F14, 0F3A, 4304), `clipinfo_ashe.py`, `clipmap_ashe.py` (->
`work_assets\clipmap_moira\compact_<set>.txt`), `animrefs_ashe.py`, `clipmaps_moira.py` (-> tools/clipmaps/moira.txt, moira_1p.txt),
`export_models.sh` (Blender 5.2, owm_survey.py; 3P keeps 287 of 304 clips, 1P 122 of 123, emotes 46 clips, intro 4).
Into the pack (`OC_ASSET_PACK=E:\claude\mods\overcraft\local-assets\pack`): `build_asset_pack.py add moira <3p glb>`, the 1P through
the same tools/blender_to_glb.py to `hero_models/moira_1p.glb`, the clips-only files copied as `moira_clips.glb` /
`moira_intro_clips.glb` (as `add_clips` does), `build_asset_pack.py ui "E:\Overwatch Archive\extracted\154088" moira` (portrait,
head, bust, card, fullbody, silhouettes; abilities biotic_grasp, secondary_fire, biotic_orb, fade, coalescence, role__support;
perks ethical_nourishment, destruction_s_divide, reversal, phantom_step), glows by `ascripts\glows_moira.py` (tools/glow_maps.py
for her two models only). Export materials: 51E6 (Submesh_7, 891 vertices) and 51E7 (Submesh_9, 630) link no texture: their .owmat names
effect textures (16E9D, 1038, 8003578206D8), overlays across her arms and chest over the coloured 51AE / 9CC6 pieces: shader 0x32 light cards, so
glow_maps.py baked them (her biotic veins' glow, M); 8210 (112 vertices at her eyes, 1.76 m) has a normal and a soft blob mask 21C98: an eye card. None is a body part
without its colour (the 9CC* body pieces all have theirs); not yet looked at in game.

### Sound events (tools/soundmaps)
Read 2026-11-29 offline (Overwatch and Battle.net checked closed before every archive read); method: [sounds](../../techniques/sound/sounds.md).
- **Voice `moira.txt`** (voice set **017B.05F**, 342 stimuli, 1016 lines): `moira.voice.<moment>` as Widowmaker's (elimination,
  multikill, melee_kill, on_fire, respawn, melee, select, death, pain, resurrected, ult_ready, call_* incl. call_good_job, ping,
  ping_warning, ping_enemy, damage_boosted, nano_boosted), plus her kit's lines:
  - `moira.voice.heal` (08D3, 0F76 #1064, raised on the healed ally; cd 15-20 s) H
  - `moira.voice.grasp_damage` (08D4, 0F76 #411, the damage beam; cd 10-20 s) H id / M when
  - `moira.voice.energy_empty` (0963, 0F76 #654; cd 30 s) H id / M when
  - `moira.voice.orb_heal` (08DC, 10E4 #231) / `moira.voice.orb_damage` (08D5, 10E4 #219), each cd 10 s, H
  - `moira.voice.orb_kill` (0925, 10E4 #353 game message 1B27 key 278A, like Widowmaker's mine kill) M
  - `moira.voice.fade` (08D6, her Fade pet's graph 1154 #217, 0.1 s in; cd 20 s) H
  - `moira.voice.ultimate` (1855, her own copy), `moira.ult.friendly` (08D8), `moira.ult.enemy` (08D7): 1007 #498 picks them
    by key F1AC / F1AB / F1AA, as Widowmaker's 0067 #210 does, H.
  - Collectible voice lines: `moira.voiceline.<slug>` (49), built by the pack's sounds step from `research/moira/extract/Unlocks`
    into `assets/overcraft/voicelines/moira.json` in the pack.
- **Effects `moira_sfx.txt`** (55 events; own = in her head, or the target's own copy; `_3p` = everyone else; LOOP = loop it again
  every loop length):
  - Biotic Grasp spray (0F76 #168 holds 1F63): `moira.grasp.spray_start` / `_3p`, `spray_loop` / `spray_loop_3p` (LOOP 9.10 s).
    There's no spray stop sound: 5E48's Stop event is 110 dB down and the 3p copies have none (H). Stop the loop.
  - Damage beam (1F31): `moira.beam.start` / `_3p`, `beam.loop` / `loop_3p` (LOOP 10.82 s), `beam.stop` / `stop_3p` (the loops'
    Stop events), `beam.lock` (735B, L that it's the lock), `beam.loop_target` (7530, when you're the target, LOOP, extra),
    `beam.kill` (2068 = 448F, extra).
  - `moira.energy.empty` / `_3p` (2802 beside the denied StateAbility #1278, M).
  - Biotic Orb: `moira.orb.choose` / `_3p` (1FD9), `orb.choose_loop` (1FCF, LOOP 6.45 s), `orb.cancel` / `_3p` (2066),
    `orb.throw_heal` / `_3p` (209F, M which), `orb.throw_damage` / `_3p` (209E), `orb.loop_heal` (LOOP 9.50) / `loop_heal_3p`
    (LOOP 14.74), `orb.loop_damage` (LOOP 5.96) / `loop_damage_3p` (LOOP 9.13), `orb.end_heal` / `_3p`, `orb.end_damage` (Stop
    events), `orb.bounce_heal` / `_3p` (contact set 0611), `orb.bounce_damage` / `_3p` (0612), `orb.tick_damage` / `_3p` (1101's
    2043 on each target, LOOP 4.55 s), `orb.nourish` / `_3p` (Ethical Nourishment perk, extra). The heal orb has no per-target
    sound (1102 holds none) H.
  - Fade: `moira.fade.in` / `_3p` (1F19), `fade.out` / `_3p` (1F1A), `fade.loop` (1F18, LOOP 8.69 s, extra, M).
  - Coalescence: `moira.ult.cast` / `_3p` (1FD3), `ult.start` / `_3p` (1F8C), `ult.loop` (LOOP 7.64) / `loop_3p` (LOOP 10.59)
    (1FC6), `ult.end` / `_3p` (1F8D), `ult.target` / `_3p` (101D, on each target, LOOP, extra).
  - `moira.melee` (the shared 0043's 5D97).
- **Not mapped** (in moira_sfx.txt's header): 1FAE, 201B / 201C, 19C2, 6520 (in 0F76, L what they are); the orb graphs' own
  one-shots (10FF 5F9E, 1100 5F99, L when); 1101 653E; Reversal's sounds; 1007's 5F7B-5F88 skin / perk twins; Stadium graphs
  52E2 / 3630; clip foley (no anim pass yet). 72DA's decode lacks two nodes (344782486, 354002828: in no dumped bank).
- **Scripts and data:** `E:\Overwatch Archive\research\moira\kscripts\sounds\` (Widowmaker's pipeline retargeted:
  voiceset_moira, moira_voice, moira_voice_gen; fx_graph_moira, fx_sounds2_moira, ww, contacts, dump_banks, extract_banks,
  measure_moira, overview_moira, moira_events / layers / table / gen). Data: `research\moira\sounds\` and `work_assets\`. The 20
  banks her skin export lacked: `research\moira\sounds\ExtraSounds\Moira\Kit`.

## Not extracted / uncertain
- The select-screen clips C1E4 (3.67 s, the pick) / C1E5 (13.27 s, the hold) aren't in the extraction (as Widowmaker's): the select
  screen and POTG cards show her idle.
- L: which 1D sign is up; beam sm[0] vs sm[1]; the 1P sel[0] / sel[1] pairs (jump, 0508, orb throws); `ult_end`'s meaning.
