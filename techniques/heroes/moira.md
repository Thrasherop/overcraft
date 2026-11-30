# Moira (hub)

Everything learned about Moira, by subject. Issue #187: **Support, Medic** (D tag 1171), the 21st hero (the owner, 2026-11-29), built after
[Widowmaker](widowmaker.md) the way she was. Up: [Techniques](../README.md) · the method: [reading_game_data](../game-data/reading_game_data.md) · no
Workshop recording of her: her movement is the data's default mover.

## Her notes and sources
- **Public numbers:** [moira.md](../../tools/reference/moira.md): BZ 2025-09 to 2026-11 (her last number change BZ 2026-10-06, a hit volume;
  her last ability change BZ 2026-06-16, Biotic Orb; nothing for her in 2026-11), W rev 412940.
- **The data map:** [moira-map.md](../../tools/reference/moira-map.md): hero 01A2, entity 1C46 / 1C47; graphs 0F76 (both fires) / 10B4-10B3 (the
  spray's heal over time) / 10E4 (orb throw) / 1E60-10FF-1102 and 1E61-1100-1101 (the orbs) / 0F7C (Fade) / 1007 (Coalescence) / 5164 (perks) /
  3E52 (values). Node by node: `E:\Overwatch Archive\research\moira\work_kit\kit_moira.md`.
- **Assets:** [moira-assets.md](../../tools/reference/moira-assets.md) (models, clip maps `tools/clipmaps/moira*.txt`, sound maps
  `tools/soundmaps/moira*.txt`, 14 emotes `emotes/moira.json`); **effects:** [moira-effects.md](../../tools/reference/moira-effects.md).
- **Code:** `dev.overcraft.moira` (`Moira` the kit, `MoiraStats` every number with its source, `MoiraState`, `MoiraSounds`),
  `entity.BioticOrbEntity`, `client.ClientMoira` (her synced look into `MoiraFx`, the orbs' tendril targets), `client.effect.MoiraFx` /
  `MoiraPalettes`, her look `HeroManager.MOIRA_LOOK`, Fade's move through `OwMovement.speedScale` / `jumpBonus`, `MoiraMathTest`.

## What her data said that the public sheets don't
- **The heal spray is projectiles, not a cone:** 20 rounds a second at 40 m/s to 15 m, 0.75 m, through everyone, 4 each (80/s), and per hit
  51 over 3 s from 0.2 s after the last (W's 17/s "after the last hit"). Built as server-side rounds (`MoiraState.Round`), no entities.
- **No hero passive and no Support role passive** (removed BZ 2026-02-10; 01C7 runs the sub-role only): Medic, 40 % of the spray's
  healing (its hit and its heal over time) back to her; orbs and Coalescence don't count.
- Energy regen's delay is 0.25 s in the data, 0.45 s on W: the data's kept. The beam's energy gain is only a formula in the data
  (3.0 per damage event over frame time): W's 21.875/s is used (L); the damage orb's is a third of it (the data's 1.0 against 3.0).

## Ours (no source gives it)
- The beam keeps its target while it stays within 1.4 m of her aim (twice the data's 0.7 pick); one of spray and beam at a time, the
  one held first; the orb bounces keeping its speed (its speed fields are unread); an enemy barrier turns it back; Reversal once an orb;
  Fade's cooldown from its end; Fade cleanses (Combat.cleanse); Coalescence's beam stops at blocks (W: pierces barriers and creatures).
- Fade hides her from everyone (Minecraft's invisibility; no see-through look for allies) and from every mob (Stealth.hiddenFrom).
- In water Minecraft moves her, so Fade's speed doesn't apply there (as every hero's moves in liquids).

## Played (2026-11-29, harness keys: the dev client's own key mappings and mouse buttons, flat world `moira1`)
Health read with `/data get` before and after; husks with their 2 armor taken off.
- Picked from the select screen on join (portrait, card: SUPPORT MEDIC 225, five ability icons) and again after a rejoin. HUD: 225, the
  energy arc and number at the crosshair, Fade and Biotic Orb boxes, the Biotic Grasp panel with the energy bar, Q.
- Spray on a hurt villager ~1.1 s: 8 -> 14.72 (84), then +4.08 (51) over the next 3.5 s. On a hurt iron golem 2 s: +164, Medic gave her
  +64 (40 %). Energy 100 -> 47.5 after 4.2 s (12.5/s).
- Beam ~2.2 s on a husk: 20 -> 8.04 (150, 65/s); her 10 -> 15.16 (64, 30/s); energy 50 -> 100 inside it. A cow and the villager in her
  aim: not locked, untouched.
- Damage orb past a husk and a cow: 87 and 90 (60/s each while in 4 m), the orb down to 5.5 m/s with them in reach, cooldown 8 s from the
  throw. Heal orb past a hurt villager and her: +142 and +125 (inside the 300 pool). It bounced off a stone wall and came back.
- Fade: ~14.5 m forward in its 0.75 s, then 5.5 m/s; `/damage` during it refused; invisible from behind, back with its effect; stopped
  at a wall; up a ladder and over the wall; off a 12 m pillar no damage (a plain walk off it: 18 -> 9). Cooldown 6 s from its end.
- Coalescence through a hurt villager, a 100-health husk and a cow in a line: the villager full, the husk and the cow ~85/s, her own
  heal; ult charge 0 for its whole length (it builds again after).
- Perks (Left Alt menu): Ethical Nourishment (the nourish sound, +41 at once), Phantom Step (Fade ~1.2 s, Shift ends it from 0.3 s,
  its jump 6.3 m), Reversal (the orb's speed turned, once), Destruction's Divide (left button: villager +~180/s, husk none; right: husk
  ~110/s).
- Clean after: G in Coalescence (charge spent, no speed buff left, back with G as usual), G in Fade (visible in Minecraft mode, the
  cooldown runs), a hero switch with an orb out (gone, fresh kit back), a death (respawned as her), the Nether with an orb out (gone),
  leaving mid-Coalescence and rejoining (select screen, full energy, nothing running). Emote Heroic played.
- A night fight (zombies, a husk, a skeleton, a villager): the beam's kill showed in the kill feed (her icon, Biotic Grasp's); she died
  twice to the skeleton: the harness aims by `/data` reads a second apart, which isn't a player's aim.
- Not tried: real mouse and keys (desktop control), a second player (her Fade seen by an ally, the orb's tendrils on another client),
  the Nether fight, lava, boats, Toggle options, the remaining 12 emotes (Mic Drop didn't start from the harness; not looked into).

## Critique fixes (2026-11-29, an independent read-only critic; each reproduced on the unfixed build first, then replayed)
- Quick melee in Fade hit for 40 (20 -> 16.8): blocked (20 in Fade, 16.8 after it). Coalescence ran on through `cut sleep` /
  `stun` / `hack`: ends on each, its charge spent. The orb reflected off an enemy Sigma bot's barrier: it passes now, and doesn't reach
  anyone through one (Barriers.between per target). Coalescence on a 100-health villager behind a glass pane: 8 -> 20; now 8 (one in
  the open beside it 8 -> 20); the spray asks the same sight. Two Moiras' (her and a bot) heals over time on one ally gave 51: now 102.
  The beam's refill on a husk with 20 armor: 47 -> 64 % in 2.2 s; now flat, 47 -> 100 %. Fade in a boat worked: refused now.
- Coalescence and the damage orb skipped the dragon: they hit its parts now (a live dragon 200 -> 177.6 in ~2.5 s). A NoAI dragon's
  parts aren't placed (EnderDragon.aiStep), so test on a live one.
- Not reproduced: the orb outliving a death (an orb whose owner is gone discards itself, OwProjectile); the explicit discard on death,
  equip and throw went in anyway. Mic Drop plays (`emote_mic_drop_1`); its earlier miss came mid-ability.
- Destruction's Divide stays held, as the data reads (MoiraStats.DIVIDE); the orb's 0.5 / 25 fields look like a size and a shared
  volley field (Illari's pylon throw carries its 0.15 radius in m_EB9D57C8; m_1DB42474 is 15-25 on many volleys), not a damping: unused.
- Coalescence's time left shows under the crosshair (Valkyrie's bar).
