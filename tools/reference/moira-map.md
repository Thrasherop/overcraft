# Moira data map, from Overwatch's game data (build 154088)

Read 2026-11-29 (#187) offline and read-only through TankLib/DataTool on the archived CASC copy `E:\Overwatch Archive\build-154088`
(`--online=false`), with Overwatch and Battle.net checked closed before every run, as [widowmaker-map.md](widowmaker-map.md).
Confidence: **H** read in the data, **M** one link inferred, **L** guess. The node-by-node reading this map condenses:
`E:\Overwatch Archive\research\moira\work_kit\kit_moira.md`; its graphs `work_kit\c_<g>.txt` / `decomp_<g>.txt` / `edges_<g>.txt`,
values `work\varvalues_3E52_out.txt`, stat rows `work\lostats_out.txt`, entities `work\ents_moira_out.txt`, options
`work_kit\herosettings.json`. Scripts: Widowmaker's, retargeted (`research\moira\kscripts\`, `kscripts\kit\`; new `heroes_list.py`,
`hero0_moira.py`, `kit\herosettings_moira.py`). No Workshop recording yet. Much of each graph is Stadium (other `.134` gates): ignored.

## Ids
- Hero **01A2.075** (037E.075 is a second, perk-less "Moira": not the playable one, L). Category **0851** (Support), tags 049B /
  015A / 0426 / 1A1E / 2031 / 11A0 / **1171** (Medic). Entity **1C46.003** (3P), 1P **1C47.003**; mover 2.0 m, r 0.5, crouch 1.25.
  Body **53AD.00C** look 6EA3 set **075B** (3P); **53AE.00C** look 6EA4 set **075C** (1P). Hand glows: child 2001 at hp **000A**
  (effect 2076), 201F at hp **000B** (effect 208D).
- Graphs: **0F76** Biotic Grasp, both fires (weapons manager 0015; 2150 energy HUD); **10B4 -> 10B3** the spray's heal over time on
  each ally; **10E4** Biotic Orb throw; orbs **1E60** (heal, graph **10FF**, per target **1102**) and **1E61** (damage, **1100**, per
  target **1101**), skin twins 6295 / 6297 / 62A2 and 6287 / 6294 / 62A1; **0F7C** Fade (spawns pet 1ED3, graph 1154); **1007**
  Coalescence (101D / 101E per-target looks, 545C voice, 605E stats); **5164** perks; **3E52** values (Hero Stats 3361); 0043 quick
  melee; 1166 tips; 01C7 shared (Medic). 38ED / 3630 / 52E2 / 38BA / 38BD: Stadium or legacy (L), not read further.
- Spray projectile **1C70.003** (visual 1F43, no model). No weapon model entity: the hands are the weapon.

## Buttons (H)
PRIMARY **xD128396E** heal spray (0F76 #178 -> #177 -> #200 -> #586 0.08 s -> volley #166); SECONDARY **xB42D90B7** damage beam
(#274 -> #273 -> State #264); ABILITY 1 **xCBF0F815** Fade (0F7C #88); ABILITY 2 **x2ADDA7B1** Biotic Orb (10E4 #88), then PRIMARY =
heal orb, SECONDARY = damage orb (hero option v50462 swaps them), E again cancels; ULTIMATE **x2DFEDC52** Coalescence (1007 #133);
melee xD19BBFFC (0043).

## Loadouts and perks
014A Biotic Grasp, 0149 Secondary Fire, 016D Biotic Orb, 0148 Fade, 014C Coalescence, 0DB7 Hero Stats, 0DAA Subrole: Medic. Perks
(006A.177 order; tier from m_4DDE5023, 1 minor / 2 major):
- minor **25AD Ethical Nourishment** (0C1D): heal orb gives each ally **30 at once** (1102 #187, once per ally per orb) H.
- minor **264A Destruction's Divide** (0CA5): in Coalescence LMB = heal only, RMB = damage only, **x1.3** (1007 #531 / #532, v65930
  0.3) H.
- major **2669 Reversal** (0CBC): E again turns the orb back (10E4 #761 on) H gate / M motion.
- major **2676 Phantom Step** (0CC0): Fade **+0.5 s** (5164 #371), jump **x1.5** (#374 v58578 0.5), and Shift ends Fade early after
  0.3 s (0F7C #478 / #488; option v74586 delays it) H.

## The numbers (data, the node that reads it)
| | Data (value id, node) | Used |
|---|---|---|
| Health, melee, speed | **225** (0A15, 3E52 #3), no armor/shield; melee 40 (02D0, 0043); 5.5 m/s (202B); regen delay 6 s (0B0F) H | |
| Spray | **projectiles**: 1C70 at **20 /s** (1BAE), **40 m/s** (2AC1), **15 m** (1BAD), size **0.75** (2AC0, M radius), **pierce 99**, from hp 000A (0F76 #166) H | |
| Spray heal | **4 a hit** (1057 -> v420) = 80 /s; plus per hit, after 0.2 s, **51 over 3 s** (10E4 / 10E3, 10B3 #170) = 17 /s (M: refreshes, doesn't stack) H | |
| Energy | max **100** (0B35, #1157); drain **12.5 /s** (1026, #1243 / #287 every 0.2 s) H; regen **0.25 s** after stopping (1DCB), ticks 0.2 s (1DCC), **2.4 /s** (1B94 x v12194, #204) H value / L rate | |
| Energy lock | empty -> no spray until **5** energy (#196 / #200) H/M | |
| Energy gain | beam damage: 0B34 **3.0** x frame / 0.016 per damage event (#210); orb damage: 0B3A **1.0** likewise (#1123) H formula / L rate | |
| Beam lock | StateTrackTargets #618: **19.3 m** (1B93 x scale), field 0.7 (v12389, L: cone radius or angle), prefers near (weights 1 -> 0.1), enemies, target hp 0001; drops a dead / 003A-tagged target, re-picks (M) | |
| Beam damage | **65 /s** (100F, #231, per second) H; a barrier or deployable in the ray (#244 filter 192) takes it instead (#229, M) | |
| Beam self-heal | **30 /s** (1BAA, #393) while the target is an enemy (#587) H | |
| Orb choice | E -> 0.1 s -> LMB heal / RMB damage (#222 / #130 / #132); throw 0.4 s (#223 / #224); cancel 0.25 s (#225) H | |
| Orb flight | **20 m/s** (2AC2) from hp 000B; **7 s** (1BC2, 10FF #605); **99 bounces** (m_360294F0); x**0.275** = 5.5 m/s while it has targets (0DCA / 0EBD, #532) H/M | |
| Orb cooldown | **8 s** (1183, #106) set at the throw (#212) M | |
| Heal orb | allies below max within **5 m** (1BD9), **75 /s** each (1BC4, 1102 #86), pool **300** healing (1BC5, #518 / #520) H | |
| Damage orb | enemies within **4 m** (1BDA), **60 /s** each (1BB9, 1101 #86), pool **250** (1BBA) H | |
| Fade | **0.75 s** (1033, #473); +250 % speed (1BB5, #115 x786680F6, M field); jump **6 m/s** (0DC6); phase state #3 / #114 (M: invulnerable, cleanse list not named) | |
| Fade cooldown | **6 s** (1BB2 -> v70092, #106 / #316) H value / M start; no elimination reset found H | |
| Coalescence | cost **2700** (0AF3 on 1C46 / 014C, M); cast **0.5 s** (#624); **8 s** (1BC8); **30 m** (1BC9); width field 4 (v11861, L unit) | |
| Coalescence rates | allies **140 /s** (116F, #202), enemies **85 /s** (116E, #205), self **55 /s** (1170, #196); hits every target in the beam (pierces) H; barriers M | |
| Coalescence extras | +**40 %** move (1BCB, #182); energy regen **x3** (1BDE, 0F76 #669); Fade usable (v842) H; no healing boost on other abilities H | |
| Medic | spray heals (tag 11AE3, the hit and the HoT) heal her **40 %** of it while hurt (01C7 #2566 -> #2576, 23D9) H; orbs / ult don't count H | |
| Support passive | none (removed 2026-02-10; 01C7 runs the sub-role only) H | |
| Perk XP | 2295 (12BF) / 3445 (12C0) (3E52 #74) M | |

Stat rows (lostats) agree: Fade 0.75 s / +250 % / jump 6 / cd 6; beam 65 / 30 / 19.3 m; spray range 15, HoT 3 s, energy 12.5;
orb 75 / 60 /s, 300 / 250, 5 / 4 m, 7 s, 20 m/s, cd 8; Coalescence 55 / 140 / 85, 8 s, 30 m, +40 %, regen +300 %; health 225.

## Data vs public numbers (to check against Blizzard's notes and the wiki)
- The spray as 20 projectiles /s at 4 each + a 51 / 3 s HoT (older public sheets: a 70 /s cone): build from the data.
- Energy regen 2.4 /s and the gain from damage (formula only): take the public rates if they differ; v12194 unread.
- Coalescence damage 85 (alt row 175 is old); cost 2700; width unknown: take the wiki's width if it gives one.
- Fade cooldown start (begin vs end) and its cleanse; Biotic Orb cooldown start (throw vs end).

## Anim aliases (for the clip maps)
| | Alias (graph #node) | Timing |
|---|---|---|
| heal spray | **04DC** (0F76 #298 / #356 / #455) | ramp 0.8 s, category 006E |
| damage beam | **047D** (#366 / #367 / #462) | ramp 0.8 s |
| orb choose | **0507** -> **0508** (10E4 #181 / #202), hold loop **0509** (#184) | 0.5 s each |
| orb throw heal / damage | **0505** (#214) / **0504** (#215) | 0.4 s state |
| Fade start / fade / end | **050A** (0F7C #127) / **000E** (#28) / **050B** (#126) | 0.2 s / 0.75 s / 0.2 s |
| Coalescence cast / start / loop | **0522** (1007 #180) / **0521** (#179) / **0175** (#286) | 0.6 / 0.8 / 0.67 s |
| quick melee | shared (0043) | |

## Effects (for the effects agent)
- Spray: projectile 1C70 visual **1F43**; 1F63 on her; 1F0E (hp 000B); 1FAE; HoT look **2074** on the ally; 35AD.
- Beam: **1F12** (hp 000A to the end point), **1F31** to the target's hp 0001 (**2061** when the target is the local player), ends
  208E / 2B89, 5882 on the target, 2068 on a kill, 19C2, 201B / 201C (contact 05F4).
- Orb: hands **1F6D** (hp 000B) / **1F6E** (hp 000A), 1FCF / 1FD9 while choosing, throws 209E / 209F, cancel 2066; orbs: heal 1E60
  visual **1F91** (child 1B42: **1F8E**), damage 1E61 visual **1F92** (child 1E62: **1F7C**); tendrils heal **1F8F** / **1F90**,
  damage **1F7D** / **1F7E**, 2043 on a damaged enemy; Ethical Nourishment 658E / 65DE; Reversal 6C52 / 6C58 / 6C73 / 6AC8.
- Fade: 1F18, 1F19 (start), 1F1A + 1FA2 (end), 207F, 5F71; Phantom Step cosmetic 696C (6BFA).
- Coalescence: **1F30** (+1F8C / 1F8D), beam **1F09** from hp 000B, 1FD3, 1FC6, contact 05F6; targets 1F42 / 2041 / 2050;
  Destruction's Divide 699F.

## Ours / unknown
- Hero options: v50462 swap orb inputs, v50464 hide ult timer, v74586 delay Phantom Step cancel (all off); no toggle-beam option.
- Unknown: v12194 / v12195, the frame-time factor in energy gain, the lock cone and ult width units, Fade's cleanse list, the
  orb's bounce fields (m_EB9D57C8 0.5, m_1DB42474 25), HoT refresh vs stack.
