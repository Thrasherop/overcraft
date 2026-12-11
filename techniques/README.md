# Techniques: how Overcraft gets built

The methods that paid off (and the ones that didn't), so they aren't rediscovered every session (owner, 2026-10-26).
It's a linked graph, like an Obsidian vault: start here, follow the links, and every note links back up. Read it
with [CLAUDE.md](../CLAUDE.md) (the rules) and [HANDOFF.md](../HANDOFF.md) (the state of play).

## How it's laid out (owner, 2026-10-27)
- One folder per subject. In it, a **general note** on the method (how to do it for any hero), and next to it
  **per-hero notes** (what that hero taught, with its numbers): [emote_reproduction](emotes/emote_reproduction.md)
  beside [kiriko_emotes](emotes/kiriko_emotes.md).
- A general note links to its per-hero examples; a per-hero note links back to the method and to the hero's hub
  ([heroes/kiriko](heroes/kiriko.md)).
- **Adding to it:** put a lesson in the note it belongs to (or a new note in the right folder), say where it came from
  (the owner, a critique, a measurement, the data), and link it from the notes that should lead to it. Lessons that
  hold for every hero go in the general note; numbers and quirks of one hero go in that hero's note.

## The map
- **Principles**: [principles](principles.md). The data first, contact checks, play before claiming, the owner's
  decisions.
- **Reading the game data**
  - [reading_game_data](game-data/reading_game_data.md): DataTool and TankLib offline, safely; ids; effects;
    statescript; research agents; the archive.
  - [status_and_cleanse](game-data/status_and_cleanse.md): what a cleanse removes and a phase prevents, read from the statuses that listen; crowd-control types; list nodes (#119).
  - [model_data](game-data/model_data.md): inside a model: hardpoints, geosets, skeleton order, the cloth chunk.
  - [workshop_recordings](game-data/workshop_recordings.md): measuring movement in the real game with a Workshop
    script, when no source has the numbers (Lúcio's wall ride).
- **Animation**
  - [animation_import](animation/animation_import.md): getting clips out and into the game; frames; additive and
    partial clips; finding the right clip.
  - [critique_parts](testing/critique_parts.md): the independent read of weapon parts, aim sheets and glows, 2026-11-04.
  - [additive_clips](animation/additive_clips.md): which clips are additive (bit 0x4 of the folder), what the
  - [aim_sheets](animation/aim_sheets.md): how the body and gun follow the aim, every hero's sheet layout; [weapon_parts](animation/weapon_parts.md): the data's magazines and vials, a table; weapon clips by rule; on-gun displays.
    exporter does with them, and adding them in the bone's own frame (#75).
  - [cloth](animation/cloth.md): cloth is sometimes animated and sometimes simulated. For Kiriko, see
    [kiriko_cloth](animation/kiriko_cloth.md).
- **Emotes**
  - [emote_reproduction](emotes/emote_reproduction.md): the method, from the data: props, hardpoints, weapons, clip
    chains, the coat, review.
  - For Kiriko, see [kiriko_emotes](emotes/kiriko_emotes.md); for Lúcio (a weapon that's an entity of its own),
    [lucio_emotes](emotes/lucio_emotes.md); for Mercy (two weapon entities, controls read raw by slot),
    [mercy_emotes](emotes/mercy_emotes.md); for Ana (child-entity props, carriers posed at rest, the gallery preview tree),
    [ana_emotes](emotes/ana_emotes.md); for Sombra (a prop's clip starting in her stance, hologram materials),
    [sombra_emotes](emotes/sombra_emotes.md); for Juno (weapons that are geosets of her body, mask bits that aren't the
    geoset bits, an intro just off her stance), [juno_emotes](emotes/juno_emotes.md); for Sojourn (weapon clips whose
    root is a bake of her carrier bone, a gun laid down and kicked back up), [sojourn_emotes](emotes/sojourn_emotes.md); for
    Sigma (a weapon clip keyed in his space that isn't his hand, props spawned by a prop's clip, a prop two heroes share),
    [sigma_emotes](emotes/sigma_emotes.md); for D.Va (a hero with two bodies: which one the clips animate, entity props
    paired with their own model's clips, a ragdoll that falls), [dva_emotes](emotes/dva_emotes.md).
- **Testing and review**
  - [hand_play](testing/hand_play.md): playing it like a player, catching glitches, test worlds.
  - [harness](testing/harness.md): the dev harness, its commands and its traps.
  - [diagnostics](testing/diagnostics.md): **lag spikes and crashes from a timestamp**: the logs/overcraft folder, /lagmark, tools/diag_lookup.py (0.3.140).
  - [visual_review](testing/visual_review.md): comparing with the real game, frames at exact times, critique agents.
  - [critique_rules](testing/critique_rules.md): the critique of the ally, barrier, Catnapper and headshot rules (fix/rules, 2026-11-04).
  - [polish_method](testing/polish_method.md): **how the polish runs work**: builder, a fresh critic each round, reproduce first, stamped raw evidence, mutations, real keys. The owner's pick; start here for any QA run.
  - [polish3](testing/polish3.md): the Nov 3 patch, Suzu on anti-heal, the wall ride for others, every push on a real client, Hyper Strike's and Rider's widgets (fix/polish-3).
  - [side_by_side_2026-11-05](testing/side_by_side_2026-11-05.md): the owner's frames of Sombra, Ana and Juno against ours: the findings, what was fixed, what still differs.
  - [polish4](testing/polish4.md): Protection Suzu's whole list off and on, Rally's double hit, Kiriko's Suzu line from the graph (#121), Whip Shot's 8 m, what removing each fix does to the tests (fix/polish-4).
- **HUD**: [reticle](hud/reticle.md): every hero's widgets at the crosshair, what the data binds and what's ours (#85). [kill_feed](hud/kill_feed.md). The kill feed's icons from the wiki's rule, what dealt each hero's
  damage (`Blow`), the kill marker from the death itself, the flashes and markers around a kill.
- **Memory**: [memory](rendering/memory.md): what the local pack costs, how to measure it without fooling yourself, what #166 changed.
- **Rendering**: [rendering](rendering/rendering.md). Minecraft 26.3's renderer, effects, glows, shadows, held items,
  fonts.
- **Sound**: [sounds](sound/sounds.md). Bound and in-the-head sounds, checking what played, voice and music from the
  data.
- **Stuns, sleeps and knock-downs**: [held](animation/held.md): the fall, the lying body, the view that drops, and its hit boxes.
- **PvP**: [pvp_latency](minecraft/pvp_latency.md): why perfect aim misses a moving player, ranked fixes with their costs, hit box sizes.
- **Minecraft**: [minecraft_26_4](minecraft/minecraft_26_4.md) (what 26.4 changed, and how to do an upgrade),
  [minecraft_26](minecraft/minecraft_26.md). Engine facts that cost time: input codes, projectiles,
  the dragon, the HUD bars, cameras. [barriers](minecraft/barriers.md): barriers as entities, what stops Minecraft's
  projectiles, blasts and hits (Sigma's, Brigitte's). [allies](minecraft/allies.md): allies and enemies, the one
  rule, and what's ours.
  [hero_hunger](minecraft/hero_hunger.md): what hero mode costs in hunger, and the lock at 3 bars.
- **Play of the Game**: [design](potg/design.md), [the reference clip, measured](potg/potg_reference.md), [the look built from it](potg/potg_look.md) (lineup, intro from the data, white, overlay, card, black, end screen, the Highlights menu). The design of the POTG and its replay, not built yet (#44): what Overwatch's
  is, when ours happens, scoring, recorded packets redrawn with ghosts in the loaded world, what's unproven.
- **Building**: [building](building/building.md). Gradle, editing safely, git on this checkout, resource names. A mob drawn and
  played as a hero (enemy heroes): [mob-heroes](building/mob-heroes.md).
- **Heroes**: [kiriko](heroes/kiriko.md), her hub; [lucio](heroes/lucio.md), his;
  [jetpack_cat](heroes/jetpack_cat.md), hers; [mercy](heroes/mercy.md), hers (her kit read node by node);
  [lifeweaver](heroes/lifeweaver.md), his (the fifth); [ana](heroes/ana.md), hers (the sixth); [sombra](heroes/sombra.md), hers (the seventh); [brigitte](heroes/brigitte.md), hers (the eighth); [juno](heroes/juno.md), hers (the ninth); [sojourn](heroes/sojourn.md), hers (the tenth and the first Damage hero; her Charged Shot on the press, from a key's event, #126,
  being built); [sigma](heroes/sigma.md), his (the first Tank, being built: the Tank role, his body box);
  [dva](heroes/dva.md), hers (the second Tank, on Sigma's Tank shell; two bodies; being built); [pharah](heroes/pharah.md), hers (the second Damage hero, Recon; a fuelled flight, rocket jumps, a T-posed 1P model); [tracer](heroes/tracer.md), hers (the third Damage hero, Flanker; a client-moved Blink, a server-run Recall, checked against a Workshop recording); [cassidy](heroes/cassidy.md), his (the fourth Damage hero, Sharpshooter; Flashbang, a client-moved roll, Deadeye's per-target locks); [junkrat](heroes/junkrat.md), his (the fifth Damage hero, Specialist; bouncing frags, a mine jump, a root, a server-driven tire with its own view)); [illari](heroes/illari.md), hers (the eleventh Support, Survivor; a charging hitscan rifle, a healing beam on solar energy, a pylon enemies can break, a flight and Sunstruck's chained marks); [torbjorn](heroes/torbjorn.md), his (the sixth Damage hero, Specialist; a turret that is a Minecraft creature, two weapons by prefixed clips).; [ashe](heroes/ashe.md), hers (the sixth Damage hero, Sharpshooter; a shell-by-shell reload, a stick her shot sets off, B.O.B. as a creature mobs can fight).; [widowmaker](heroes/widowmaker.md), hers (the last Damage hero, Sharpshooter; a charged scope, a grappling pull, a mine that poisons and reveals, Infra-Sight as outlines through walls); [moira](heroes/moira.md), hers (the 21st, Support, Medic; a spray of rounds on biotic energy, a lock-on drain, bouncing orbs, Fade, Coalescence)

## Reference material (research outputs, not techniques)
`tools/reference/`:
- [kiriko-reference](../tools/reference/kiriko-reference.md), [kiriko-sounds](../tools/reference/kiriko-sounds.md),
  [kiriko-voice](../tools/reference/kiriko-voice.md), [kiriko-effects](../tools/reference/kiriko-effects.md),
  [lucio-effects](../tools/reference/lucio-effects.md).
- [sounds-round8](../tools/reference/sounds-round8.md), [music-round9](../tools/reference/music-round9.md).
- [enemy-heroes-plan](../tools/reference/enemy-heroes-plan.md) (#46: enemy heroes at night, the defaults and kits).
- [movement](../tools/reference/movement.md), [perks](../tools/reference/perks.md),
  [fonts](../tools/reference/fonts.md), [comms-reference](../tools/reference/comms-reference.md),
  [lucio](../tools/reference/lucio.md); D.Va's [dva](../tools/reference/dva.md), [dva-map](../tools/reference/dva-map.md),
  [dva-plan](../tools/reference/dva-plan.md); Pharah's [pharah](../tools/reference/pharah.md), [pharah-map](../tools/reference/pharah-map.md); Tracer's [tracer](../tools/reference/tracer.md), [tracer-map](../tools/reference/tracer-map.md); Cassidy's [cassidy](../tools/reference/cassidy.md), [cassidy-map](../tools/reference/cassidy-map.md); Junkrat's [junkrat](../tools/reference/junkrat.md), [junkrat-map](../tools/reference/junkrat-map.md); Illari's [illari](../tools/reference/illari.md), [illari-map](../tools/reference/illari-map.md); Torbjörn's [torbjorn](../tools/reference/torbjorn.md), [torbjorn-map](../tools/reference/torbjorn-map.md).; Ashe's [ashe](../tools/reference/ashe.md), [ashe-map](../tools/reference/ashe-map.md).; Widowmaker's [widowmaker](../tools/reference/widowmaker.md), [widowmaker-map](../tools/reference/widowmaker-map.md), [widowmaker-assets](../tools/reference/widowmaker-assets.md), [widowmaker-effects](../tools/reference/widowmaker-effects.md).; Moira's [moira](../tools/reference/moira.md), [moira-map](../tools/reference/moira-map.md), [moira-assets](../tools/reference/moira-assets.md), [moira-effects](../tools/reference/moira-effects.md).
- The critiques (`critique-*.md`).
