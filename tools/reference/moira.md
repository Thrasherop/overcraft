# Moira in live Overwatch: numbers and sources (research, 2026-11-29)

**BZ** = Blizzard's live patch notes (`https://overwatch.blizzard.com/en-us/news/patch-notes/live/YYYY/MM/`), every month 2025-09 to
2026-11 read 2026-11-29 for her lines and for role / sub-role / global lines (earlier history through W's dated log, which agrees
with BZ line for line where both were checked: 2026-01-08, 2026-02-10, 2026-03-10, 2026-06-16, 2026-10-06). 2026-11 holds no Moira
line. **Her last live number change is BZ 2026-10-06** (torso hit volume 27 -> 25); the last ability-number change is **BZ
2026-06-16** (Biotic Orb 50 -> 60 dps, 65 -> 75 hps, damage pool 200 -> 250); the last line naming her is BZ 2026-08 (bug fix: "Nano
Boost was removed from Moira when she used Fade"). **W** = the Overwatch wiki through its MediaWiki API
(`overwatch.weirdgloop.org/api.php`): Moira rev **412940** (2026-11-27T19:04:48Z); Sub-Roles rev 413107, Roles rev 401659, Melee
rev 402309, read the same day. Requests carried a generic user agent and no personal data; the raw pages stayed in the scratchpad
(`moira_web/`).

Confidence: **H** BZ and W agree (or W gives it and BZ's history leads to it); **M** one source; **L** sources disagree.

Left out (not the live game): **Stadium** (powers, items, its own orb numbers: BZ 2026-06-16 Stadium sets orbs back to 50 / 65 / 200),
**Community Crafted** (BZ 2026-06-30: grasp heal range +100 %, orb steered until its first bounce, Coalescence drains ult charge and
can be cancelled after 25 %; Medic sub-role +2.5 % team healing per Medic instead of self-heal), **Quick Play Hacked** (BZ 2026-07-30:
Medic 40 -> 30 %), **April Fools / Underwatch** (BZ 2026-04-01: orb tethers to an ally, 8 / 10 m), 6v6, PvE.

**Patches that touched her (live)**: **2023-04-11** Fade usable in Coalescence, ult move speed 50 -> 40 %, grasp lingering heal 2 ->
3 s; **2024-02-13** health 200 -> 250, grasp damage 50 -> 65, lock-on 0.6 -> 0.7 m, quick melee 30 -> 40 (global); **2024-04-16**
grasp damage 65 -> 60, ult self-heal 50 -> 55; **2024-08-20** health 250 -> 225, grasp damage 60 -> 65; **2024-09-17** ult damage 70 ->
85; **2024-11-12** grasp self-heal 24 -> 30; **2025-02-18** perks (Vanish, Uprush, Ethical Nourishment 50, Contamination);
**2025-06-24** grasp healing 70 -> 80; **2025-08-26** Vanish / Uprush / Contamination out, Destruction's Divide (25 %), Reversal,
Phantom Step in, Ethical Nourishment to minor at 30; **2026-01-08** ult cost -7 %; **2026-02-10** Destruction's Divide 25 -> 30 %;
Support role passive removed; sub-role **Medic** (25 %); **2026-03-10** Medic 25 -> 40 %; **2026-06-16** Biotic Orb buff;
**2026-10-06** torso hit volume 27 -> 25.

## The kit now (W rev 412940 unless noted)
| | Number | Conf |
|---|---|---|
| Health | 225, no armor or shields (BZ 2024-08-20); 5.5 m/s (default); no passive of her own | H |
| Support role passive | none: removed BZ 2026-02-10 ("Global regeneration after 6 seconds remains unchanged"); it used to cut regen delay 6 -> 3 s (W Roles) | H |
| Medic (sub-role) | "Healing allies with your weapon also heals you": self-heal 40 % of the healing dealt (BZ 2026-03-10, from 25 % on BZ 2026-02-10); no ult charge from it; stacks over several allies; healing modifiers on target and Medic apply (W Sub-Roles). Medics: Kiriko, Lifeweaver, Mercy, Moira | H |
| Perk XP | minor 2295, major 5740 (no Moira perk-cost line in BZ 2025-09..2026-11) | M |
| Biotic Grasp, heal (primary) | 80/s on impact (4 per 0.05 s; BZ 2025-06-24 70 -> 80) + lingering 17/s (3.26 per 0.192 s) for 3 s after the last impact; slow beam projectile 40 m/s, 15 m, no radius, pierces allies and enemies, not enemy barriers; spray cone width not given; 0.08 s startup; needs 8 energy to start | H (cone: not given) |
| Biotic energy | pool 100 (W gives it in %); spray costs 12.5 %/s (8 s from full); passive regen 2.4 %/s after a 0.45 s delay; damage beam regen "15.6 %/s" in the infobox but "21.875 per second (25.715 with passive, 16 %)" in the notes; orb damage restores "a small amount"; passive regen +200 % during Coalescence | L (beam regen) |
| Biotic Grasp, damage (secondary) | 65 dps (12.48 per 0.192 s; BZ 2024-08-20), no headshot; self-heal 30/s (5.76 per 0.192 s; BZ 2024-11-12), separate from the damage; 20 m; hitscan beam, soft lock-on, 0.7 m acquisition radius vs heroes (BZ 2024-02-13); no ammo | H |
| Biotic Orb | one 8 s cooldown for both; 0 + 0.4 s cast; projectile 20 m/s, 5.5 m/s while tethered to a target; 7 s max; bounces off walls (count not given), pierces heroes, passes barriers but doesn't tether through them; heal 75/s (14.4 per 0.192 s) in 5 m up to 300; damage 60/s (11.52 per 0.192 s) in 4 m up to 250, no headshot, not vs objects (BZ 2026-06-16); amps raise the rate, not the pool | H (W tooltips 302.6 / 204: L) |
| Fade | 6 s cooldown; 0.752 s + 0.048 s recovery; +250 % speed (19.25 m/s, ignores the speed cap); jump +6 m/s (up to 4 m high); 15 m max; invulnerable, invisible, phased, cleanses most effects; can't shoot; can pick up health packs; usable in Coalescence (beam off meanwhile) and to cancel quick melee (it still hits); blocked by mobility locks (BZ 2023-06-13); no elimination reset | H |
| Coalescence | 2700 points (BZ 2026-01-08 -7 %); 0.496 s cast; 8 s channel; hitscan beam 30 m, 1.375 m radius, pierces barriers; allies 140/s (26.88 per 0.192 s), self 55/s from the start (BZ 2024-04-16), enemies 85/s (16.32 per 0.192 s; BZ 2024-09-17), no headshot; +40 % move (7.7 m/s, ignores cap); healing +50 % for a while when no ally is in the beam; damage amps raise damage, not healing; stun / knockdown / hack ends it; only Fade usable | H |
| Quick melee | 40, 1 s cooldown, 2.5 m, active 0.128 s, 0.528 s recovery (W Melee) | H |
| Destruction's Divide (minor) | hold primary for pure healing or secondary for pure damage, +30 % (BZ 2026-02-10): allies 140 -> 182/s, self 55 -> 71.5/s, damage 85 -> 110.5/s; pure damage drops the self-heal | H |
| Ethical Nourishment (minor) | the orb's first 30 healing on each ally is instant (BZ 2025-08-26) | H |
| Reversal (major) | reactivating Biotic Orb reverses its direction | H |
| Phantom Step (major) | Fade +0.5 s (0.75 -> 1.25 s) and jump +50 % (+6 -> +9 m/s, 4 -> 6.3 m high); Fade can be cancelled by pressing it again | H (6.3 m vs "+50 %": M) |

Disagreements: W's 2025-06-24 log puts "Healing per second 70 -> 80" under "Secondary Fire", but it is the primary's heal (the
infobox's 80/s). W's Roadhog match-up gives Biotic Grasp "20 metres", which is the damage beam (heal 15 m). Orb tooltips (302.6 heal,
204 damage) predate the 250 pool and disagree with the 300 / 250 shown. The energy regen lines don't add up (above). Global regen:
BZ 2024-02-13 said "after 5 seconds"; BZ 2026-02-10 says "after 6 seconds" (the newer one stands).
