# Overcraft: changes by day

A day-by-day log of development: releases, features, bugs fixed, investigations, and what's waiting on the owner.
Newest day first. Issue numbers are on https://github.com/Thrasherop/overcraft/issues. From 0.2.0 on, every build
handed out has its own version (`gradle.properties`), shown in the pause menu next to the asset pack's.

## Not in a build yet

- **"Good job!" is spoken by every hero (0.3.179, #218).** Tapping the wheel key as Lúcio, Jetpack Cat, Mercy, Lifeweaver or Ana
  only wrote the chat line. Their clips were on hand but had never been mapped, so no asset pack held them. They now use the lines
  they say when a teammate gets a kill, as the other heroes do.
  - **No need to download the full pack again:** `overcraft-assets-addon.zip` (0.5 MB) goes beside the pack in `mods/`. A full pack
    built from 0.3.179 on already holds the clips, and the game then ignores the add-on.
- **D.Va's ";)" voice line can be picked and heard (#218).** It had been built into the pack under an empty name. It's in the add-on too.
- **Silent lines no longer hold a hero's voice (#218).** Pharah's Jet Dash and a resurrected Sombra have no line in Overwatch, but
  the game still treated each as talking, so for 2 seconds the next line was dropped. Barrage also asked for a sound the data doesn't
  have; what you hear is unchanged.
- **The "Missing sound for event" warnings are gone (#218)**, and a unit test and the pack builder now both refuse a sound that
  has no clip behind it.

## 2026-12-24: 0.3.178

- **Sound levels balanced from the game data (#217).** Each hero's sounds had been raised as a group until their loudest one hit
  full scale, so heroes and families that are quiet in Overwatch played as loud as the loud ones. Each sound now plays at its level
  from the data, against the others.
  - Lúcio's own songs are 15 dB quieter. The songs others hear are 31 dB quieter, and his wall ride stays under the music.
  - Emotes are 4.5-16 dB quieter, and sounds others hear from Jetpack Cat, Mercy and Lifeweaver are quieter.
  - Weapons and abilities that were already at their data level are unchanged.
  - Kiriko's sounds and the match music have no data levels, so they're unchanged.
- **Overcraft sound settings (#217).** Esc, then Options, then SOUND has sliders for All Overcraft sounds, Weapons and abilities,
  Music, Voice lines and Emotes, plus a link to Minecraft's own sound screen. In Minecraft mode, Minecraft's Music & Sounds screen
  has an "Overcraft Sounds..." button. Changes apply at once, even to a song already playing, and are kept in
  `config/overcraft-sounds.json`.

## 2026-12-18: 0.3.177

- **Flying over lava no longer burns you (#214, a player's report: "dragged to hell").** Minecraft's server runs its own physics for
  each player, and its copy of a hovering Jetpack Cat kept falling, reaching lava up to about 3 blocks under her. Every hero in the air
  is held to their real fall now.
- **F places the held block in hero mode (#215).** Doors, chests and buttons still come first; other items (buckets, flint and steel)
  still do nothing.
- **Jetpack Cat is a block's size (#216):** 0.6 x 0.95 m, her camera low; she flies through a 1 x 1 hole. Her model, her hit area and
  her effects moved down with her.
- **G in a tight space crawls at once** instead of hurting you in the wall for a tick (single player).

## 2026-12-15: 0.3.176

- **G near the ground no longer kills Jetpack Cat or Juno (#212, a player's report).** Minecraft counted her whole flight down as a
  fall. Now a fall counts from where G ended her flight, and Juno's slow hover isn't a fall. G high up still is one.
- **The Overwatch menu no longer looks for the asset pack on disk every frame (#213)**, or fills the log when there's an old pack.

## 2026-12-12: 0.3.175

- **Illari's rifle held shows each shot at no lag (#194):** 1 of 4 shown in 3 s before, 4 of 4 now; 100 and 200 ms as before, taps
  unchanged.

## 2026-12-12: 0.3.174

- **Torbjörn: Molten Core then a melee** shows the Quick Melee the server does. With the hammer out, a melee pressed within a round
  trip of the ult showed a hammer swing the server refused (4 of 4 at 100 ms); now shown and answered at 0 and 100 ms (#194).

## 2026-12-12: 0.3.173

- **Jetpack Cat fires 4.48 volleys a second**, as the wiki gives, not 5: her wait was rounded to whole ticks (4.46 to 4). Lúcio's
  volleys likewise 0.935 s apart, not 0.95.
- **Shots shown at the press with no lag (#194).** Played on one machine (no ping), some guns showed almost nothing at the press and
  every shot came a moment late: Jetpack Cat 3 of 18 shown in 3 s held, Juno's volleys 1 of 5. Juno's client paced her volleys 53 ms
  slower than the server, Jetpack Cat's server fired faster than her client, and once one shot came unshown the client never got
  ahead again. Now 13 of 14 and 4 of 5 at no lag, and all at 100 ms. Illari's rifle at no lag still shows 1 of 4 (her charge).

## 2026-12-12: 0.3.172

- **Torbjörn's weapon swaps show right as you press (#194).** From a review of 0.3.163, each reproduced at 0, 100 and 200 ms first:
  - a Quick Melee during the swap to the hammer swings at once, as the server does; it used to show nothing and the swing came
    unshown (3 of 3, now shown and answered at every lag);
  - a melee and a swap in the same tick: the old weapon's melee, as the server (it showed the new one's: refused, and the server's
    swing unshown, 2 of 3);
  - hammer to gun with the button held: the rivets come at their own pace after the swap; at no lag 1 shot was shown and 5 came
    unshown in every run (the hammer's 0.6 s gap was kept), now 5 or 6 shown, an odd one off by one in 4 of 15 runs.
  Not changed: Molten Core pressed with the hammer out, then a melee within the round trip, still shows a hammer swing.

## 2026-12-12: 0.3.171

- **Juno: a quick melee in a volley no longer puts off the next one.** Since 0.3.169 the melee's own wait was added to the
  volley's 0.45 s: the next volley came 21 ticks after the last instead of 15 (0.3 s late). Found by a review of 0.3.169;
  reproduced with a log of the volley's ends (wait 6 -> 15 after a melee), fixed (6 -> 9, volleys 15 ticks apart).
- **Torbjörn's rivets in Overload show at his real rate.** His client paced them by Kitsune Rush alone: at 100 ms, 3 s held in
  Overload showed 5 of the 9 the server fired (4 unshown); now 9 of 9.
- (From 0.3.169, worth knowing: guns whose interval isn't a whole number of ticks now fire at their stated rate even without
  Rush: Junkrat 1.43 -> 1.5 a second, Torbjörn's rivets 1.82 -> 1.96, D.Va's pilot gun 6.67 -> 7.)
- Dev: \`tools/dev.py\` prints an error reply on stderr too, so a script that hides its output still shows a wrong command.

## 2026-12-12: 0.3.170

- **Brigitte's flail swings faster in Kitsune Rush** (#211), as every other weapon does.

## 2026-12-12: 0.3.169

- **Kitsune Rush speeds up every gun** (#211): Widowmaker's hip fire, Sombra's and Tracer's guns got nothing from Kiriko's ult, and Cassidy, Ashe, Pharah, Juno, Ana, Torbjörn and D.Va's pilot gun less than its +50 %; now all fire half again as fast in it.

## 2026-12-12: 0.3.168

- **Torbjörn's hammer in Kitsune Rush and Overload** (#194): his swings show at the pace the server makes them; under both, one swing in thirteen was shown that never happened.

## 2026-12-12: 0.3.167

- **Changing heroes says "bed or spawn"**: a player who never slept in a bed changes heroes at the world spawn, and the select screen and the "go back" message now say so.

## 2026-12-12: 0.3.166

- **D.Va's ";)" voice line** no longer shows in the voice line list as a line that plays nothing; a pack built from now on gives it a working name ("Winky face").

## 2026-12-12: 0.3.165

- **D.Va: G no longer heals her** (#207): what she has lost carries across G both ways, so pressing G twice no longer refills a hurt mech, and a pilot hurt in Minecraft mode comes back hurt.
- **Spears push heroes again** (#209): a spear's stab knocks a hero back in hero mode, as it does in Minecraft mode.
- **Kill feed** (#210): a player's death shows only where Minecraft's chat would tell it (the show_death_messages rule, team death-message visibility), and players with no hero picked see the feed too.

## 2026-12-12: 0.3.164

- **Lifeweaver's Quick Melee shows as you press** (#194), unless he has Sow the Seed (then a press may throw the seed, which stays the server's).

## 2026-12-12: 0.3.163

- **Torbjörn's hammer and weapon swaps show as you press** (#194): the swap takes its 0.4 s on your screen at once, the hammer's swings (held or Quick Melee) no longer wait a round trip, and Quick Melee with the rivet gun out shows like everyone's.

## 2026-12-12: 0.3.162

- **D.Va keeps her whole health in Minecraft mode** (#207): 675 (27 hearts), like every hero keeps their own. It was her pilot's 175 (7 hearts), less than a 200-health hero, so a swap to D.Va looked like health that never came back.
- **Burning no longer drags a flying Jetpack Cat to the ground** (#209). Fire, lava and other hurts that push no one no longer send a hero the server's stale copy of their motion.
- **The kill feed shows every kill to every player** (#210), as Overwatch's does for the whole match (it was only within 64 blocks), and it shows in Minecraft mode too.
- **Creepers flee Jetpack Cat** as they flee cats (#206): a player playing her in hero mode, and the enemy Jetpack Cat.
- **Statistics for time as each hero** (#208): Esc, Minecraft Menu, Statistics, General: "Time as <hero>", "Time in Hero Mode as <hero>" and "Time in Hero Mode".

## 2026-12-11: 0.3.161

- **Overcraft now runs on Minecraft 26.4** (#199), with Fabric API 0.169.3+26.4 (same Fabric Loader and Fabric Language Kotlin). It's 0.3.160 otherwise. A 26.4 build doesn't load on 26.3, so the server and every player move to 26.4 together. Copy your worlds first: Minecraft gives no backup prompt when a 26.3 world opens on 26.4.
- A creeper's blast throws a hero 2.0 blocks, as on 26.3 (26.4 had made it 3.3).

## 2026-12-11: 0.3.160

- **Brigitte's quick melee shows as you press it** too (#194): it's a swing of her flail, and a melee tap while holding the flail no longer holds back the swings that follow.

## 2026-12-11: 0.3.159

- **Quick Melee shows as you press it** (#194): the swing and its sound (a hit's or a miss's, judged by what your screen shows) no longer wait a round trip. Brigitte's flail, Torbjörn's hammer and Lifeweaver's seed are unchanged.
## 2026-12-11: 0.3.158

- **Heroes draw faster again:** their models are posed on spare processor cores while the game prepares the frame. Five enemy heroes close by: about 49 to 59 fps (42 before 0.3.157).
## 2026-12-11: 0.3.157

- **Heroes draw faster:** each of a model's vertices is written in one call. Five enemy heroes close by: 42 to about 51 fps (RTX 3070 laptop).
- If heroes make your game slow on a laptop, check Minecraft runs on its graphics card: Windows Settings, Display, Graphics, javaw.exe, High performance. Ours had been running on the built-in Intel graphics.
- **Other players move on your screen 50 ms closer to where they really are** (#194): the server sends each player's place every tick, not every second one as Minecraft does. Measured with a strafing player 15 m away: drawn 105 ms behind the server before, 55 ms now. It costs an estimated 13 KB/s more network for a whole server of ten players.
## 2026-12-11: 0.3.156

- **Moira's heal spray shows as you press** (#194): its start, its sound and its look no longer wait a round trip for the server (at 100 ms of added lag her hand hadn't moved 80 ms after the press; now the spray is out). The loop you hear and the healing rounds stay the server's. With her energy out, or her right button held first, nothing is shown early, as the server won't spray. Her drain beam's start shows as you press too; what it locks onto stays the server's (an enemy's place differs between your view and the server's, so a lock shown early would jump).
- **Mercy's staff beam shows as you press** (#194): it locks onto the ally your game would pick by the server's own rules, with its lock and start sounds, and lets go as you release. Before, the beam came a round trip late and stayed a round trip after you let go. If the server hasn't taken that lock within a round trip, the beam drops and that ally isn't picked again for a second.

## 2026-12-11: 0.3.155

- The hero select's top line now says what Esc does, as its footer does: with no hero yet it said "Near your bed ... Esc to keep yours" when H opened it away from a bed, and on rejoining with a hero it said "Esc: play as yourself" while Esc kept the hero (found playing a fresh survival world).

## 2026-12-11: 0.3.154

- **Illari's taps show as you click** (#194): her rifle's charge was judged by what the client last heard, a ping old, so with
  any lag most taps waited for the server. Now it's judged by what the charge will be when the press arrives.

- **Fewer phantom shots** (#194, found by a review): Sigma holding both buttons (sending his barrier) showed a volley every 1.4 s
  that never came; D.Va tapping Defense Matrix while firing showed volleys under it; Brigitte under Kitsune Rush swung faster than
  the server (9 swing sounds in 4 s where it swings 7). A shot's other possible sound or clip no longer swallows the next one's.

## 2026-12-11: 0.3.153

- **Sigma's Hyperspheres throw as you click** (#194): the throw and its sound come about a ping sooner. Now every hero's main weapon
  shows as you click but Mercy's and Moira's beams.

## 2026-12-11: 0.3.152

- **D.Va's Fusion Cannons show as you click** (#194), as the other guns have since 0.3.148: their sound and tracers come about a ping sooner.
  Precision Fusion still waits for the server.
- **Brigitte's Rocket Flail swings as you click** (#194), its sound and swish too.

## 2026-12-11: 0.3.151

Server and players all need this version (Moira's sounds changed on both sides).

- **Enemy heroes keep out of lava and fire.** On an island in a Nether lava lake six of fourteen walked in round their target within 10 seconds (D.Va's Boosters,
  Lucio's speed, strafing at the edge); now none do, and they wait at the edge for a target that went in. A blow can still throw them in: a knockback stick sent a Lucio in.
- **Two Moiras at once: one letting go of her beam no longer silences the other's** (and the same for the spray and Coalescence). Each client now keeps
  every other Moira's loops on her; your own come from the server as before. Two enemy Moiras on one target: no sound in 33 of 68 moments before, none now but at a beam's first tick.
- **Enemy Kiriko no longer Swift Steps through a closed door or a pane into a house** to reach a hurt monster on the other side. Your own Swift Step doesn't either.
- **A raised shield stops enemy Sigma's rock knocking you down**, and enemy Lucio's shots pushing you. His Soundwave and Illari's Outburst still push, as Minecraft's explosions do.
- A sleeping happy ghast keeps its height (it fell 16 blocks).
- Enemy supports don't heal a Wither, a Warden, an Elder Guardian or the Ender Dragon (a Wither beside a Lucio went from 100 to 104.6).
- Enemy Juno's torpedoes fly on when her body goes a second after her death; they vanished in the air.
- Lifeweaver knocked down in the middle of his dash keeps the knock's push (found by reading; not seen in the game).

Also tried with every enemy hero: a 6-deep pool (all swim to the edge and fight from the water), a closed room 3 blocks high (all fight, none ends up inside a
block), a village with an iron golem (the golem fought them; no villager was hurt by a stray rocket or grenade).

## 2026-12-11: 0.3.150

Server and players all need this version.

- **Every hero comes as an enemy at night (owner: "Dva, Sig, Kiri, all of 'em"; #202).** The 13 that were missing: D.Va, Sigma, Kiriko, Lucio, Jetpack Cat, Mercy,
  Lifeweaver, Ana, Illari, Sombra, Brigitte, Moira and Juno. How many come hasn't changed (the game rules `enemy_hero_chance` and `enemy_hero_cap`).
  - Each fights with its own weapon and one to three abilities, no ultimates. D.Va ejects from her MEKA once and fights on with her Light Gun.
  - The supports heal other monsters, at half their healing (ours). Kill them first.
  - Against a player in iron with an iron sword each falls in 4 to 11 seconds and costs 1 to 9.5 of 20 health.
  - Sombra doesn't hack, and Ana's Sleep Dart lasts 2 seconds on a player who isn't in hero mode (ours).
- **Heroes' weapons no longer eat armour.** Minecraft takes at least 1 durability off every piece for every hit, and a beam hits 20 times a second: 15 seconds of
  an enemy Moira's beam broke a whole iron suit. Now it wears at Minecraft's own pace: 27 of the chestplate's 240 in the same 15 seconds. This goes for players' weapons too.
- **Asleep or knocked down in Minecraft mode, you can't hit, dig or use items.** A sleeping player killed a pig.
- **Put to sleep or knocked down in the air, creatures fall.** They hung there, a Pharah five blocks up.
- **More frames with several heroes in view.** Fourteen enemy heroes in front of you: 11 to 38 fps on the development computer, five: 27 to 43. From three heroes on, they're
  drawn a little coarser, the far ones first.
- Heroes more than about 10 m away no longer have strips of their costume stretched between their legs (D.Va's MEKA most of all; since 2026-11-21).
- **Slept, knocked down and stunned creatures show it (owner: "they should visually be knocked down"; #203).**
  - Heroes play their own Overwatch falls: down on their back, lying, and getting up (over the last second of a sleep, or half a second after a hit wakes them).
    Stunned ones reel. Kiriko and some others have no stun clip of their own and reel from the hips (ours).
  - Mobs fall over too: upright ones on their back, animals on their side, spiders legs up. A body that dies lying stays lying.
  - **Your own view drops to the ground and gets up with you**, by the first-person clips' own camera; your arms go with it. You can't turn your aim while held, as in Overwatch.
  - Shots hit the body where it lies: each hero's lying body was measured from the drawn model, and the head still counts as a head. Turrets, torpedoes,
    ofuda, Deadeye and B.O.B. aim at the lying body; they used to aim at chest height over it. Health bars, names and the sleep's "Z"s come down with it.
- **The hero's arms in Minecraft mode are off by default (owner; #204).** Options, Hero, "Hero arms in Minecraft mode" turns them back on. It's set to off
  once for everyone: the old default had been saved with any other option you changed, so it can't be told from a choice.
- Illari's rifle no longer stays on screen in Minecraft mode with hero arms on (#192).
- Options: no empty heading for a hero without options of their own; the two weapon keys' names fit their rows.

## 2026-12-11: 0.3.149

- **Minecraft 26.4 (owner: "create an issue to upgrade it to 26.4"; #199), on its own branch, `feature/mc-26.4`.** Every player and the server must move
  together: a 26.4 build doesn't load on 26.3. Copy a world before opening it on 26.4; Minecraft doesn't offer to.
- The Highlights list says where a play happened, not where you were when it was scored (a fight in the Overworld, then the End's portal, said THE END; #205).
- The Highlights key isn't shown on the hero's Controls page until the list opens.
- Play of the Game and highlights open in the hero's own arms. For up to a second or two the play showed Minecraft's bare arm, while the hero's were still loading;
  they're now loaded during the intro, and no hero's view shows that arm while loading.
- The first replay of a session opens without stopping the server: its code is read from the disk while the card is up. On a slow disk the server had stopped for
  up to 4 s there, behind a white screen. In a freshly started game the play is now on screen 1.4 s after the cut to white, and 0.8 to 1.0 s after it later on.
- With Improved Transparency on (Video Settings), heroes' shadows are the same soft grey as without it. They were nearly black.

## 2026-12-11: 0.3.148

Server and players all need this version.

- **Hero mode eats by itself (owner: "have food auto eat once at 3 bars that is configurable"; #196).** Down to 3 hunger bars, one item of food
  from your inventory is eaten at once, the hotbar's first, without stopping you shooting. Never food with an effect (rotten flesh, raw chicken, golden apples,
  suspicious stew, chorus fruit). Options, Hero, "Eat automatically": off, or 3 to 9 bars.
- **Ultimate lines are heard at any distance (owner: "ult lines should be hearable globally"; #200)**, in the same dimension: allies and enemies each get their own,
  from the hero's direction. Before, nothing past 64 to 80 blocks. How loud far away is ours: half. You also hear your own copy of your line,
  which nine heroes didn't.
- **Keys of their own per mode (owner: "have a seperate set of keybinds (like F5) between hero and normal"; #197).** Minecraft's keys that work in both
  modes (camera, screenshot, player list, hide the HUD, commands...) and other mods' can have another key in hero mode: Options, Controls, at the
  bottom. Minecraft's own Controls screen is Minecraft mode's set. Both start the same.
- **Your own shots show at once (#194's third idea)**, not after a trip to the server: the gun's kick, its sound and the muzzle flash, about your ping sooner. The hit
  itself still comes from the server. Not yet: beams, D.Va's mech, melee weapons, and a thrown weapon in flight.

## 2026-12-11: 0.3.147

PvP (owner: "it just feels very latency bound"; #194). Server and players all need this version.

- **A shot hits what you saw.** Minecraft draws other players where they were 130 ms ago, plus your ping, and shots were tested against
  where they are now. Your game now tells the server what your screen showed, and every shot, beam, melee and lock-on is tested against that.
  Perfect aim at a moving player, before and now: body shots 17 of 120, now 60 of 60; head shots 10 of 60, now 60 of 60; with both
  players strafing 4 of 60, now 60 of 60. The same with 80, 150 and 300 ms added to the shooter's messages.
- **It fires on the click**, not at your game's next tick: 25 ms sooner on average, 50 at most.
- **Thrown weapons and rockets fly among the players as you see them**: kunai led at a runner, 29 of 61 before, now 59 of 61. Someone who
  changes direction while it's in the air still dodges it.
- **Heroes are hit on their own model's body (owner: "The hitbox should be based on the actual hero model, right?")**: their own shape standing,
  running each way, crouching and in the air, and their own head. It was Minecraft's 0.6 x 1.8 box for nearly all of them: 39% of Ana
  stuck out of it. F3+B shows the shapes: green the body, red the head. Walking, doors and mobs keep Minecraft's box.
- The price, as in Overwatch: you can be hit a moment after stepping behind a wall on your own screen.

## 2026-12-10: 0.3.146

- **The mod is called Overcraft again (owner: "We can also remove the "mystery mod" bit and call it overcraft again").** Bundles are
  built from `main` now, as `overcraft-<version>.jar`. The players' `mystery-mod-assets.zip` keeps working; the old mystery-mod jar has to go.
- **`/stop` no longer hangs (owner: "/stop halts... LIke, 10+ minutes"; #195).** Once Minecraft's server is marked stopped, work other
  threads hand it runs on those threads, and the counter the server waits on could be left wrong for good: it waited for ever. Reproduced by
  forcing that race: without the fix the stop still hung at 280 s with no chunk left to save; with it, 4 to 5 s. While stopping,
  chunks are written without waiting for the disk to confirm each one, and each file is confirmed whole; the log says every 5 s what's left.
- **A slow disk no longer freezes the game as badly (#201).** When chunks pile up because the disk is slow, the mod stops waiting for
  it to confirm each, and confirms each file every 30 s instead. It says so once in the log.
- **The replay recorder never waits for a chunk to load or save (#201)**: two freezes in the players' lag marks, 9.9 s and 29.5 s, were that wait.
  Its chunks are compressed and written in batches. Stats and highlights are saved on their own thread.
- **Diagnostics for memory (#201).** A dedicated server nearly out of memory writes a `memory-*-server.txt` of everything in it. The minute line
  says how many chunks are whole and how many only half made (a ring Minecraft keeps round each player), and how many wait to be saved.

## 2026-12-10: 0.3.145

- **The asset pack is found again (owner: "v144 broke a lot of assets").** The 0.3.143 and 0.3.144 bundles were built under the name
  "Overcraft", not "Mystery Mod", and the mod looks in mods/ for a pack named after itself. It looked for `overcraft-assets.zip`, passed
  over the players' `mystery-mod-assets.zip` and ran on placeholders. Either name now works under either build. The pack itself is
  unchanged: 0.3.139's is still the right one. `tools/make_bundle.py` makes the bundle and refuses a jar with the wrong name.

## 2026-12-10: 0.3.144

- **`/bugreport` takes screenshots (owner: it "should ask to send a screenshot", "multiple screenshots if they want that"; #193).** Beside the
  book are small pictures: the game as it looked when you typed the command, and your seven newest screenshots. Click the ones to
  send, up to six. Nothing is sent unless it's picked. They land in the report's folder as `screenshot-1.jpg` and on (at most 1920x1080).

## 2026-12-10: 0.3.143

- **Neutral mobs are enemies (owner: "Unless something is explicitly friendly (e.g. a villager, iron golem) then they are
  attackable. Full stop."; #190).** Pigs, wild wolves, calm endermen, piglins, bats: every lock, beam, mine, turret and area takes
  them, and they pay ult charge like any enemy. `Allies` had a third group for them ("bystanders", our own rule), so each new weapon skipped them
  again; the group is gone. Friendly stays: villagers, iron, snow and now copper golems, allays, your side's players and pets.
  A turret and B.O.B. pick what's fighting first, a pig only when nothing is. Armor stands aren't locked on. Enemy heroes
  still leave livestock alone. A cow still scores nothing toward Play of the Game (owner, 2026-11-12). Pings mark any of them red.
- **Hero mode makes you hungry (owner: "right now you experience no hunger but that ended up being kinda busted"; #191).** Minecraft
  charges nothing for walking and heroes never sprint, so running was free. It now costs 80% of Minecraft's sprinting, on the ground and
  in the air. `/gamerule overcraft:hero_hunger <0 to 1000>` sets the percent; 0 is none.
- **Too hungry, no abilities (owner; #191).** At 3 hunger bars or fewer (where Minecraft stops you sprinting) abilities and the ultimate
  are off, their boxes crossed out, and a message says why and to eat; weapons, quick melee and passives still work. Hunger in hero mode
  now stops at 3 bars, not 4 (#43), and still never starves a hero. An ability begun just before isn't cut short (10 s, ours). Creative is exempt.
- Being hacked or too hungry also stops the abilities on the right mouse button that a hack let through: Brigitte's shield, Defense Matrix, Soundwave,
  Frenetic Flight and Hotfix, and Lifeweaver's dash.

## 2026-12-10: 0.3.142

- **`/bugreport` (owner: "creates a client and server side log, and then presents a book UI to type an explanation"; "low
  friction"; #189).** Both logs are taken the moment the command runs, then a book opens to write in. The player's game sends
  its side by itself. Each report is a folder on the server, `logs/overcraft/bugreports/<time>-<player>/`: `report.txt` (who,
  as which hero, where, what they wrote), `server.txt`, `client.txt`. `/bugreport <what happened>` skips the book. Escape, a
  death or a disconnect keeps the draft for the next `/bugreport`, and the logs are kept even if nothing is ever written. The
  server's console shows each one as it comes in; `py tools/diag_lookup.py <logs> --bugs` lists them. Before it's sent, the
  player's log loses their computer's account name and any network address. How it works: `techniques/testing/diagnostics.md`.
- Played on the dev client (its own server), real keyboard: Enter, `/bugreport`, both logs on the server within a second; a
  long text scrolls; Enter makes a new line; Escape, then `/bugreport`: the draft is back, the same report; Tab, Tab, Enter
  sends; the one-line form; a second report within 30 s refused; killed while typing, respawned, `/bugreport`: the draft is
  back; Cancel; a report after a restart holds the earlier session's log. Found and fixed: the scrolled top line was cut, the
  scroll bar sat on the page's edge, the Java version was taken for a network address. Send and Cancel were pressed by key and
  by the harness: the simulated mouse's clicks didn't register in the game (nor on Minecraft's own book's Done). Not tried: a
  real mouse, a dedicated server, two players, a slow connection.

## 2026-12-05: 0.3.141

- **Kicked for "floating too long" on a server (#188).** A hero who stays in open air without falling for over 4 s (Illari's
  Captive Sun, and any hover, glide or hold in the air) was kicked by a server without `allow-flight`: Minecraft's own anti-fly
  check. Hero mode now clears that count every tick; Minecraft mode keeps the check. Mercy's Valkyrie and Jetpack Cat already
  had Minecraft's permission to fly. Each time a hero stays up that long the day log says so (`FLOAT <player> (<hero>)`), so
  the next logs name the heroes that caused the speedrun's ten kicks. Reproduced and tested on the dev client with
  `/ocdiagtest noflight true` (its server then checks as a dedicated one without allow-flight): Illari in Captive Sun,
  rising then hovering, kicked about 4 s in ("Flying is not enabled on this server"); the same steps with the fix flew and
  landed; the same build with the fix switched off (`/ocdiagtest floatfix false`) kicked again. Driven through the harness's
  key presses (the screen showed no game window), not a real keyboard. Not tried: a dedicated server, the other heroes.

## 2026-12-05: 0.3.140

- **Diagnostics for a dedicated server (owner: "significantly more logging so that you know what was happening and why during
  lag spikes, crashes"; "be careful not to hammer disk too hard").** `logs/overcraft/` on the server and each player's game: a
  day log (a heartbeat a minute, joins, heroes, deaths, commands, warnings, slow ticks), and a report per lag spike, hang, crash
  or mark with the stuck thread's stacks sampled while it happened, where the tick went (packets, each dimension, entities by
  type, autosave, each of the mod's systems), the players and entities, memory and GC, and the minute before. `/lagmark [note]`
  for any player marks a moment on both sides. Minecraft's crash reports name the mod's report. Read them with
  `py tools/diag_lookup.py <logs> "<time>"`. Everything detailed stays in memory until a report needs it; one low-priority
  writer thread; the folder is capped at 256 MB. How it works: `techniques/testing/diagnostics.md`.
- The 2026-12-01 speedrun's logs, read: the one real crash was Minecraft's watchdog (a chest's treasure-map loot searching for a
  structure while chunk saving held the disk); two stalls (23 s, 12 s) the log can't explain; 10 kicks for "floating too long".
- Tested (dev client, its own server): forced stalls of 0.6 s (a spike report) and 3.5 s (a hang report at 2 s, then a spike),
  a forced crash (Minecraft's report with the section, the mod's report, the line), `/lagmark` from the player (both reports,
  the chat line; a second within 15 s refused), heartbeats on both sides. Not tried: a dedicated server (the owner runs it:
  it needs its EULA accepted), a second player, real keys (the screen was locked: keys sent didn't reach the game).

## 2026-11-29: 0.3.139

- **Moira, hero 21 (#187, owner: "we actually need to add moira next").** Support, Medic, 225 health, her whole kit from her
  data (build 154088) and the live patch notes (her last number change BZ 2026-10-06; nothing in 2026-11): Biotic Grasp's heal
  spray (projectiles, 80/s plus 51 over 3 s after, 100 energy drained 12.5/s) and drain beam (19.3 m lock, 65/s, heals her 30/s,
  refills energy 21.875/s), Biotic Orb (heal 75/s in 5 m / damage 60/s in 4 m, bounces, 7 s, 8 s cooldown), Fade (0.75 s,
  invulnerable and unseen, +250 % speed, 6 s cooldown), Coalescence (2700, 8 s, 30 m: allies 140/s, enemies 85/s, herself 55/s,
  through barriers, her ult pose and her hand up in first person), Medic, the four perks, HUD (energy, orb, Fade, the ult's
  timer), select card, models, sounds, voice, 14 emotes. Every number in `MoiraStats` names its source. A critic's ten findings
  fixed and replayed (melee in Fade, sleep/hack/stun ending Coalescence, the orb passing barriers, the Ender Dragon, two Moiras'
  heals, line of sight, Fade while riding...). Record: `techniques/heroes/moira.md`.
- Played by hand (2026-11-29, real mouse and keys; aims by `look`): picked on join, from H (Moira, Ana and back), after two
  deaths and on a rejoin; spray on a hurt villager 4 -> 10.4 in 1 s then +4.1; beam on a husk -10.1 in 2 s, her +5; damage orb 86
  on the husk and 84 on a cow; heal orb 4 -> 13.3; Fade (hands gone, V did nothing inside it, 40 after); Coalescence through a
  villager (to full), a husk (-81/s) and a cow (killed), charge spent; G off and on; a night fight in a normal world (beamed
  zombies, killed by about 25 of them, back as Moira); both perk picks in the Alt menu, Phantom Step's second Shift ends Fade.
  Coalescence's look came back twice from play (a hard-edged wedge in her view, a short cone from behind, her body not posed:
  owner, "coalesence isnt animated as it should be"): now the data's ribbons, flowing, soft-edged, her ult clips. The damage
  orb drew as a flat square: its swirl is baked round now (`SPHERED`).
- **The asset pack's glows are back.** The 0.3.137 / 0.3.138 bundles had 4 of the pack's 86 glow tables (most heroes' lit
  parts unlit): rebuilt, and `build_asset_pack.py zip` now refuses a pack with gaps. `ASSETS_NEEDED` is 0.3.139 (an older pack
  has no Moira and is flagged in the pause menu).
- Looked into, not merged: Tracer's floating select-screen pistol (#183): her data keeps the right pistol 39 cm off her palm
  for the whole hold; she keeps her idle (branch fix/tracer-showcase).
- Not tried: a second player with her (an ally healed, an enemy Moira), lava, boats, the Nether in a fight, 13 of her 14 emotes.

## 2026-11-25: 0.3.138

- **Animal heads take hits (#186, owner: "sheep, chickens, cows, etc don't register hits when you hit the actual head").**
  Minecraft's server knows one box per mob, around its body, and an animal's head is drawn mostly outside it (a sheep's from
  0.38 to 0.88 m ahead of its middle; its box ends at 0.45 m), so a shot through the head went through nothing. Every hero's
  hitscan, beam and projectile now also tests the head as Minecraft draws it: read from Minecraft 26.3's own models by a dev
  command ("headboxes", HeadBoxDump) into overcraft/head_boxes.json (83 mobs: farm animals, horses, wolves, hoglins, ravagers,
  spiders...), turned with the mob's body, scaled with it, its baby head where the model has one. A front-headed mob's
  headshot uses that head too. Not followed: the head turning or nodding (a grazing sheep), a cow's and a chicken's babies (their
  renderer picks the baby model another way: box only, as before), melee, Minecraft's own arrows.
- Played, one dev client, real mouse, still 1-health mobs side-on 7 m out (dead = gone from the client):
  - Before, Cassidy at a sheep: past the head alive, torso front dead, middle of the head alive, front of the head alive
    (hb_s2_*).
  - After: past the head alive, torso dead, head middle dead, head front dead (hb_f_*); a cow's head dead, a chicken's head
    dead, just past the chicken's head alive; Kiriko's kunai at the sheep's head dead, past it alive (hb_k_*).

## 2026-11-25: 0.3.137

- **The asset pack in mods/ wins over an old one (owner: "a ton of assets seem to be missing").** The game looked for
  `.minecraft/overcraft/overcraft-assets.zip` before the pack beside the jar in `mods/`, and earlier install notes put the pack in
  that folder. So a new build with its new pack in mods/ ran on whatever old pack was still there: no portraits, hero models,
  ability icons or sounds, and no warning (the version check only flags packs older than 0.3.31). Now mods/ comes first, and the
  log names any other pack it ignores. The outdated-pack message points at mods/ too.
- **The bundle ships the slim asset pack (owner, 2026-11-25: "we can officially use slim assets. it looks fine").** 1.39 GB
  instead of 2.38 GB: textures over 2048 px halved, animation indexes packed (tools/slim_glb.py).
- Played, one dev client at the launcher's default 2 GB:
  - Reproduced: the shipped pack in mods/ and an old pack (2026-11-02) in overcraft/. The log loaded overcraft/'s; the hero
    select showed letters for portraits, blank ability icons, no Kiriko model; 1652 "Missing sound" lines
    (run/screenshots/ma_old_select).
  - Fixed, same two packs: the log loads mods/' and warns about the other; portraits, icons and Kiriko back; 10 "Missing sound"
    lines, as with the pack alone (ma_fix_select, ma_select).

## 2026-11-22: 0.3.136

- **Tab scoreboard: MIT (#184).** A fifth column, damage mitigated this run (Overwatch HP): what Brigitte's and Sigma's barriers
  took (up to what they had left), what D.Va's Defense Matrix ate, what Sigma's Kinetic Grasp absorbed. Armor's reduction isn't
  counted. Reset with the dragon like the rest.
- **Enemy heroes no longer see stealthed Sombra (#185).** An enemy hero within 4 m in sight still spotted her (stealth's
  close-range detection, which every mob used), and the enemy Torbjorn's turret never checked stealth at all. Now the enemy
  heroes and that turret see her only while she's revealed (hit, Hotfix). Other mobs keep the 4 m rule.
  The owner's case (an Ashe shooting and chasing from 10+ m after the 1.3 s reveal ended): a hit reveals her 1.3 s, Ashe fires
  every 1.2 s, and a target was only dropped every half second, so an Ashe mid-aim could still fire just after the reveal
  ended, and that hit revealed her again. Minecraft's own target goal also put a cleared target straight back
  (TargetGoal.canContinueToUse falls back to the one it remembers). Now an enemy hero drops a hidden Sombra the tick she's
  hidden, and no target goal keeps one it can't see.
- Played, one dev client, real keys and mouse:
  - MIT: Sigma from the select screen, a bow skeleton 14 m out at night, RMB barrier in front; the barrier took its arrows;
    Tab: MIT 238, the other columns as before. Not tried: Brigitte's barrier, Defense Matrix, Kinetic Grasp (same counter,
    one line each), a second player's row.
  - Sombra (a fresh flat world, noon, no mob spawns): an enemy Cassidy summoned frozen; E to throw the Translocator, E to
    teleport (stealth), then the Cassidy moved 3 m from her and let go. Before: he shot at once and kept on (18 -> 2.9 in 10 s).
    After: no shot for the rest of stealth, his first ~7 s after the teleport (as it ended). From 18-22 m he didn't shoot on
    either build. Revealed: 1 damage while stealthed with him 3 m away, he fired within half a second. Not tried: the enemy
    turret (changed from reading its code), Hotfix's reveal, other enemy heroes.
  - Ashe (owner's follow-up): an active enemy Ashe 13 m out, Sombra teleported into stealth, then 1 damage to reveal her.
    Before (the 4 m change only): the reveal ended at :39.14 and Ashe still hit her at :39.48. After: two trials, no Ashe hit
    from the reveal until stealth's end (~7 s after the teleport). The exact chase-and-shoot loop the owner saw wasn't
    reproduced end to end here; its cause was found in the timings and Minecraft's TargetGoal source.
  - Seen in passing: closing the first client hung on "Saving world" (the shutdown watchdog fired; its stack is Minecraft's
    chunk tickets, no mod frames); not looked into further.

## 2026-11-21: 0.3.135

- **Cassidy walks as himself (#179).** Out of Deadeye he walked in Deadeye's hunched, gun-forward stance. His move tree has two
  walk sets; measured by pose, the one we played is Deadeye's. Now his own walk plays, and Deadeye's only during Deadeye.
- **Enemy heroes lag far less (#180).** Eight enemy heroes in view took the game from 30 fps to 13 (each hero's whole mesh is
  built on the CPU every frame). Heroes far enough away now draw a lighter copy of their mesh, chosen to be about one screen pixel
  of detail at their distance, so it isn't seen (a scope's zoom keeps the detail). Hero shadows fade out by 16 m, as Minecraft's
  own do. Measured: the same eight, 25-26 fps (the window's 30 cap); the mesh's share 30 ms a frame down to 11.
- **No more crumpled heroes on the POTG end screen (#181).** Sojourn (and Ana, Brigitte) stood hunched. Several heroes' select
  poses are named differently in their data and weren't found, so they stood in their combat stance; the cards also took a frame
  100 s into the pose. Now every hero with a select pose shows it on the cards and the select screen (Sojourn, Cassidy, Pharah,
  Torbjorn, Sigma, Junkrat newly), a couple of seconds in. Tracer keeps her idle: in her select pose the pistol floated (#183).
- **Tab scoreboard (#182).** In hero mode, holding Tab shows each player's hero, eliminations, deaths, damage and healing for
  this run (since the last dragon), your team on top and any other team below. Minecraft mode keeps Minecraft's list. No
  assists or mitigation yet: they aren't counted (mitigation added in 0.3.136).
- Played, one dev client, real keys and mouse:
  - Cassidy: walked forward, back and sideways in third person (upright, gun at his side); Q, then walked (Deadeye's set).
    Before the fix the same walk showed the hunch.
  - Lag: eight enemy heroes 8-14 m out at night, 13 fps before; with the change 25-26, switching it off and on twice
    (`timing lod off|on`); the same view side by side showed no difference.
  - End screen: every hero three at a time (dev `endcards`) before and after. Before: Sojourn, Ana, Brigitte hunched. After:
    all upright; Tracer's floating pistol found and kept out. The select screen checked for Sojourn, Cassidy, Tracer, Ana.
  - Tab: zeros at first; shot a zombie with the revolver (4 shots), Tab: E 1, DMG 250; died, Tab: D 1; G to Minecraft mode,
    Tab: no scoreboard.
  - Not tried: a second player on the scoreboard or another team's rows, a real POTG's end screen (the dev one shows the
    same cards), lag on a slower machine.
- General play before main (fresh client, fresh survival world `general135`, real keys and mouse):
  - Every hero (all 20) picked on the select screen with H at a bed, each firing its primary at a NoAI mob: each took
    damage (health read after). Shots that read no damage were checked: a miss, a target spawned in a tree trunk, the snow
    ledge blocking Brigitte's flail (it hit at 2 m in the open), Kiriko's ofuda on the right button (the kunai hit).
  - Mercy's beam healed a hurt villager 5 to 16.9 of 20. Died four ways (a fall, slain by wild zombies twice, burned by
    a spreading forest fire), respawned with the button each time; hero mode came back, Minecraft mode stayed.
  - Save and leave, Singleplayer, rejoin: the select screen on join, Kiriko picked from it; Tab kept the run (D 3,
    DMG 4,436, H 190).
  - Minecraft mode in survival: mined with a wooden pickaxe, crafted planks in the 2x2 grid, placed planks and a chest,
    stored the planks and found them on reopening.
  - Found: clicks at the window's right side went to another window over it (the harness, not the game). Not explained:
    what lit the tree that burned (no ability places fire blocks).

## 2026-11-20: 0.3.134

- **The freak list (owner).** Players on it get their own Tree of Life as Lifeweaver: the owner's own cast line in place of
  "Life protects life" (allies and enemies hear the same line), and a model of the owner's in place of the tree once it is in the
  pack. Everyone else casts the normal one. `/addfreak <name>`, `/removefreak <name>` and `/freaks` (operators); by name,
  any case, so offline players can be added; saved per world in `<world>/overcraft/freaks.json`. SaltySardines is on it by
  default.
- Asset pack: `py tools/build_asset_pack.py freak [<model file>]` builds the line from `local-assets/raw/freak/` (its 0.6 s
  of padding cut at each end, mono, levelled to the normal line's peak) and, given a file, the freak tree's model
  (`hero_models/lifeweaver_tree_freak.glb`). A full `sounds` build keeps the line. Players need a fresh asset zip to hear it.
  Until the model arrives the freak tree is drawn as the normal tree. It grows in and out over 0.5 s and plays any of the
  tree's clips it has.
- Played with real keys on a fresh world, as Lifeweaver picked on the select screen:
  - The list starts as saltysardines.
  - Off the list: the normal tree and its "Life protects life" subtitle.
  - `/addfreak Kiriko` (typed in chat), then cast: the "Lifeweaver: ultimate (freak)" subtitle, with no normal line.
  - With a stand-in model in the pack (the petal platform, removed afterwards): the stand-in stood where the tree goes.
  - `/removefreak Kiriko`: the normal tree and its line again, and the world's `freaks.json` back to `["saltysardines"]`.
  - Not tried: a second player hearing the line.
- The owner's model (Upturned_Foot.stl, in `local-assets/raw/freak/`): `tools/freak_model.py` builds it (run by
  `build_asset_pack.py freak <file>`). The STL has 1.09 M triangles in millimetres with no colour, so it is cut to
  40,000 (860 KB), scaled to the tree's 6.5 m (11.5 m long), stood with its base's middle on the root, and given one skin
  colour. Played: cast with Q and the mouse as a freak, it grew in at the tree's spot and stood on its mound; seen from
  above and 20 m out (screenshot run/freak_foot_ingame.jpg). The tree's healing and hit box are the normal tree's.

## 2026-11-20: 0.3.133

- **Server freezes, the rest (#178):** checked 0.3.132 on a dedicated server (view distance 10, fresh worlds, one seed,
  the old chunk loading switched back on for an A/B): portal trips 2.1-3.1 s -> 0.4-1.0 s, a long shot 233 ms -> none.
  The first hero pick after a server start still froze it 2.3 s (one run 7.4 s): thread dumps showed the replay engine's
  classes loading on the server thread. Three changes:
  - **Replay classes warmed up** in the background as the server starts (`ReplayWarmup`, 187 classes, about 2 s off the
    server thread): the first pick on a dedicated server 2.3 s -> 0.6 s, the rest ordinary ticking.
  - **One recording starts a tick:** after a POTG every player's recording restarted in the same tick (four players, one
    0.54 s freeze); now one a tick (four ticks of about 0.15 s), which also spreads their 5-minute rolls.
  - **Tracer's Recall** builds its free-spot list once, not on every Recall into a block: same list, same order, so she
    lands where she did; 4-5 ms -> about 1 ms (measured: it was never the 100 ms first guessed).
- Played (real mouse and keys by desktop control, plus the harness for set-up): Tracer's pistols and Recall (clear spot:
  back to it; filled spot: the nearest free place), Ana's rifle healing a villager 4 -> 16 and her Sleep Dart, Widowmaker
  at 30 m, Pharah's rockets, Sojourn's railgun; a POTG with three bots (played through, recordings restarted on four
  consecutive ticks); Save and Leave, Singleplayer, rejoin, hero select, READY; H mid-game to change hero; death and
  respawn. A scripted sweep of all 20 heroes' fire buttons gave the same hits with the new block rays as with Minecraft's
  own. Not tried: several real players on a dedicated server.

## 2026-11-20: 0.3.132

- **Server freezes of several seconds in multiplayer (#178):** the Play of the Game recorder, when a player's recording
  started (joining, picking a hero, every portal trip, a respawn into another dimension, everyone at once after a POTG
  showing), loaded every chunk in view that wasn't loaded yet, one after another on the server thread: 4.6-6.7 s each,
  measured (67-126 chunks). It now records only loaded chunks; the rest are recorded when the game sends them normally.
  Hitscan and other block rays (88 of them, every hero) also loaded each chunk they crossed: a Cassidy shot into fresh
  land cost 140-225 ms. They now read unloaded chunks as empty (`Rays.clip`). Played (dev client, view distance 16, fresh
  world): join 2.1 s (one-off new-world startup; was 5.7-6.6 s), into the Nether 0.8 s (was 4.6 s), back to the Overworld
  at 4000,4000 0.55 s (was 6.2 s), four Cassidy shots level into fresh land: no tick over 100 ms (was 140-225 ms each). A
  POTG played afterwards shows the spawn area complete, chunks that weren't loaded when its recording began included. Not
  tried: a dedicated server, several players.

## 2026-11-19: 0.3.131

- **Ashe's comms wheel voice lines (#174):** the wheel showed raw keys ("overcraft.voiceline.ashe.girl_who_has_everything")
  and played nothing: her line list was in the local pack but her sounds and names weren't (a pack sounds build from before
  she joined it). Rebuilt with `build_asset_pack.py sounds`: her 42 lines, nothing else lost (3081 -> 3123 events). The wheel
  now lists only lines the pack has a sound for, so a list without its sounds can't show raw keys again. Played: the voice
  page shows "Spell on You", "Life Is a Highway"..., and picking one says "Ashe: Life is a highway." **A player's asset zip
  needs rebuilding for her lines.**

- **Ashe's and Widowmaker's scopes slow the mouse (#173):** fully scoped, Ashe turns at 60 % and Widowmaker at 30 % (the data's
  zoomed-aim sensitivity: Ashe 14FC #565 0.6, once read as a move speed; Widow 001B #115 0.3), as Ana (30 %) and Silver
  Bullet (60 %) already did. Reproduced: a 100 px mouse move turned 15 degrees scoped and unscoped for both. After: 9 for Ashe,
  4.5 for Widowmaker, 15 unscoped, five runs each.
- **Ashe's voice lines (#174):** her own moments had no cooldowns, and five were never said. Now: "Step it up, Bob!" /
  "Thanks, Bob" as B.O.B. ends without or with a kill, "They got Bob!" when he's destroyed, her dynamite kill line, and her
  Coach Gun kill line. Played with subtitles on; before, B.O.B.'s end said nothing. A Coach Gun kill in the same instant
  as the shot stays silent: her Coach Gun grunt outranks the kill line in the data (60 against 50) and holds her voice.
- **Gamerule `overcraft:enemy_hero_cap` (#175):** at most this many enemy heroes around a player for another to come, 0-64,
  default 2; 0 stops them. The cap is now counted out to 128 m, Minecraft's spawn reach: counted to 64 m, heroes spawned
  past 64 m never saw each other (played at chance 100 and cap 6: 12 within 64 m, 23 within 128). After: cap 6 held at 6
  for a minute of night; cap 0 let none come while zombies kept spawning. Both enemy-hero gamerules have names in the list.
- **Junkrat's mine jumps stack (#176):** his mine's launch adds to his speed (the data's add-a-vector kind, 096A #262), not
  sets it, so mines in a row build on each other; on the ground Minecraft's small resting fall speed isn't taken off. One
  mine out at a time stays: a throw removes the mine already out without a blast (096A #231 -> message 0511 -> 096B #263).
  Same keys and timing: the triple went 17.05 m before, 18.75 m now; one ground mine 6.4 m both.
- **The menu doesn't hint at the POTG (#177):** no Highlights item and no Highlights key screen until the world's dragon has
  died ("Kill the Ender Dragon to unlock your highlights" showed before). After the kill it comes back at once: Minecraft's
  own "killed" flag stayed false until a reload, so the mod keeps its own (overcraft/potg/dragon_killed). The key is now
  just "Highlights". Played: hidden in a fresh world, there right after a kill, the list opened.

## 2026-11-18: 0.3.130

- **Catnapper's aim shows its whole reach (#171, the owner's clip of the real game):** a big flat disc on the ground the
  size of the landing's knockdown (5.5 m out, 11 m across), its rim, and rings rippling out across it. Ours drew only small
  rings 3-4 m across above the ground and two small glows, so the owner never saw an area marker. Played: the disc and rings
  around the aim point on the platform.
- **A player carried by Catnapper hangs on her rope like Lifeline's tether (#142, owner's answer):** they were held at a
  point under her. Their own client now runs the rope (as for Lifeline), at the carry's length (their height and 1 m), and
  their movement keys are off while carried. Played with two clients on a dedicated server: on the ground the carried player
  stayed 2.79 m from her with forward held; when she flew up they were lifted with her, 2.6-2.9 m away, up to y 130, and
  dropped when the carry ended.
- **D.Va respawned in Minecraft mode had the mech's 675 health at plain size:** her hero mode wasn't on the new player yet
  when the respawn measured her body. It is now copied first. Reproduced: G, die, respawn: max health 54. After: 14 (the
  pilot's 175), and G then gives a full mech (54).

## 2026-11-18: 0.3.129

- **D.Va picked from Minecraft mode got the pilot's health in the mech** (found in a D.Va QA pass): the pick measured her
  body while hero mode was still off (out of hero mode she counts as the pilot), then turned hero mode on, so she stood in
  the mech's body with 175 health and no armor. The pick now turns hero mode on first. Reproduced with G, then `/changehero
  dva` (and the select screen takes the same path): max health 14 (175). After: 54 (675) from Minecraft mode and from hero
  mode.
- **The rest of the D.Va pass:** Fusion Cannons hit a husk 6 m off (20 -> 7.96; aimed a little down: the mech's eye is higher),
  Micro Missiles 20 -> 10 with their cooldown running, Boosters carried her 13.2 m in a second, Defense Matrix's meter drained
  while held.

## 2026-11-18: 0.3.128

After an independent critique of 0.3.120-0.3.127 (Play of the Game):
- **A recorder that fails no longer strands highlights:** before, every recorder was stopped unsaved and their highlights
  still pointed at zips that would never come, holding the tidy back all session and letting the dragon's POTG pick a play
  with nothing to show. Now each is closed as at a roll (a healthy one with a highlight is zipped), and a broken one's
  highlights are dropped. (Found by reading; not reproduced, it needs a recorder to fail.)
- **The tidy waits only for a segment still recording or zipping:** a highlight whose zip will never come is dropped instead.
  Played: a 746 play replaced a 500; seg-8.zip stayed while seg-11 recorded, and went once watching zipped seg-11.
- **A VICTORY owed to a solo viewer who left** isn't shown at their next showing.
- **A viewer killed during a highlight's card** ends the showing at once, not at its watchdog. Played: killed 1.5 s in,
  the showing ended at 5.1 s (it waited 37 s before); a normal watch after it played through.
- Checked and fine: the Minecraft-weapon kill rule against every hero attack with the player as the direct source (all go
  through Combat.damage, so they carry a hero blow), and a healthy recording never misses a chunk-cache entry.

## 2026-11-18: 0.3.127

- **Catnapper's aim over water (#171, perhaps the owner's case):** aimed at water, the marker and the landing went to the
  bottom, so the marker was hidden under the water (reproduced: a 4-deep pool, no ring and no paw lines). They now stop at
  the water's surface. Played: the ring on the pool's surface; the dive landed there, afloat, no damage. Aimed while
  swimming (eyes under water), the aim still goes through the water to the bottom ahead, where she can see it (a first
  try stopped it in the water 0.3 m in front of her).

## 2026-11-18: 0.3.126

- **A viewer who leaves during the card and comes back** isn't pulled into the replay without a viewer's protections (#172),
  and a showing whose last viewer left ends at once, card or not. Played on a dedicated server: kicked during a highlight's
  card, the showing ended 2.3 s in ("the last viewer left"); back in the world, a new watch started at once. Before this last
  part, the empty showing waited for its watchdog (37 s) and no other highlight could be watched meanwhile. (The rejoin into
  the replay itself wasn't reproduced on the old build first.)

## 2026-11-18: 0.3.125

The last client items of the POTG review (#172), found by reading the code:
- **A minimized window finishes its end screen on time:** the end screen's clock only moved while frames drew, so a minimized
  viewer never said it was done and the server held the world to its worst case. It now moves each tick. Played minimized:
  "end screen over (every end screen done)" 7 s after the replay. (The old build wasn't played minimized first.)
- **A lost END gives up sooner:** a little after the server's own watchdog would have ended the showing (about 50 s for a
  POTG), not a flat 90 s.
- **Won't fix:** a resource reload (F3+T) during a showing silences its music; Minecraft's sound engine restarts and the track
  can't resume where it was, and restarting it from the top would be out of step.

## 2026-11-18: 0.3.124

The last of the POTG review's bookkeeping (#172), found by reading the code; not reproduced in play:
- **The end screen's mob list** is saved at most every 10 s during a fight (it wrote on the server thread every second), and
  always at a stop and at the dragon; it's written whole, then moved into place. A 9th mob that hurts players is followed
  (up to 64), not reset each second by the top-8 trim. Played: a husk fight, saves 10 s apart, its 225 damage kept.
- **A death just after a kept window** takes only the latest window in reach again, so two highlights of one play no longer
  end up the same.
- **Two plays of the same score:** the earlier one is the POTG (it went by the order of the players' folders).

## 2026-11-18: 0.3.123

- **A corrupt highlight ends at once instead of hanging (#172):** a zip with a broken chunk cache made the replay re-read the
  broken file for every missing chunk and crawl until the POTG's watchdog (reproduced: 37 s, 311 load errors). An unreadable
  chunk cache now ends the stream, and a stream that fails tells the showing it's over (it used to stop the viewer without
  saying so). Played: the corrupted copy ended 1 s into its replay with the player back and "Exception while viewing replay";
  the restored zip and another highlight played through.
- **Not reproduced:** a player riding a boat stays aboard through a POTG (single player). **By design:** under the 300 High
  Score floor, any other category wins (the patent's rule).

## 2026-11-18: 0.3.122

- **A kill by Minecraft's own weapons no longer scores for Play of the Game (#172):** an arrow shot in Minecraft mode, with G
  pressed before it landed, scored +250 (reproduced). Now a kill made with the player's bare hit and no hero blow, or with a
  Minecraft projectile or TNT, scores nothing. Played after the fix: the arrow kill, nothing; Cassidy's shot and Kiriko's kunai
  (which hurts directly, with no hero blow recorded), +250 each.

## 2026-11-18: 0.3.121

More of the POTG review (#172), on how highlights are stored:
- **A segment's zip is written beside it and moved into place when whole,** so a crash mid-zip can't leave a partial zip that
  a highlight trusts.
- **The zips a new highlight replaces stay until its own segment is zipped** (before, they were deleted at once, and a crash
  before the new zip lost both). Played: a 1500 play replaced a 450; seg-3.zip stayed while seg-9 recorded, and went once
  watching zipped seg-9 (13.7 MB, no `.part` left), which then played.
- **A segment that fails to zip drops its highlights** (and says so in the log) instead of listing a dead one all session.

## 2026-11-18: 0.3.120

Play of the Game, after the owner's heavy review round (#172; four independent critics). Each was reproduced in the game first
where play could reach it, then played again on the fix.
- **A dedicated server crashed when a player watched their own highlight** (found in this round's play): the viewer's recorder
  was stopped from the zip's writer thread, by then the new segment the server thread was recording into. Both are stopped on
  the server thread now, and a recorder that fails drops its segment instead of the server.
- **Eyes of ender score again:** since 0.3.104 an eye goes in only from Minecraft mode, where nothing scored. Progression (an eye,
  the portal, an end crystal, a first entry) now scores in either mode while a hero is picked. Old build: eye in, no score; now
  "+100 eye of ender placed".
- **D.Va's mech breaking no longer scores an ult** (old build: "+150 (ult)" and a highlight saved for it). Self-Destruct still does.
- **With friendly fire on, hurting or killing an ally scores nothing** (old build: an ally villager's death, +250 and a highlight).
- **Watching a highlight:** the pointer is hidden for the whole showing; the dragon fight's music stops for it and comes back
  from its loop once you're back (it played over the highlight before); and if the dragon dies while you watch, the highlight
  ends there and you get VICTORY once back (it was lost). Played on a dedicated server.
- **`/stop` during a replay** ends the showing first, so its viewers are saved (7 diamonds given just before the watch were there
  after a restart).
- **An unreadable `highlights.json`** is kept as `highlights.json.bad` and no segment of that player's is deleted that session
  (before, the empty list made the next tidy delete every kept zip). The last POTG's time is written whole, then moved into place.
- **Not reproduced:** a player dead when a POTG starts gets their death screen and Respawn back afterwards (single player, the
  dev command).
- **Dev only:** the harness `state` has `cursorShown` and `endMusic`.

## 2026-11-18: 0.3.119

- **A hacked enemy hero uses no abilities (#46):** under Sombra's hack an enemy Tracer no longer Blinks, an enemy Torbjörn
  doesn't throw his turret and an enemy Ashe doesn't fire her Coach Gun; their guns still fire, as a hacked player's do.
  Pharah keeps her Hover Jets (a passive). Played: with no hack a summoned Torbjörn had his turret out within 5 s; hacked for
  10 s, none at 3, 6 and 9 s, and he threw it once the hack ended.
- **Dev only:** the asset pack's `zip --slim` build option (see the commit), for the owner's playtest of a smaller pack.

## 2026-11-18: 0.3.118

- **A game rule for enemy heroes (owner):** `/gamerule overcraft:enemy_hero_chance <0-100>`, the percent of natural night
  zombies, skeletons and husks that come as an enemy hero instead. 0 turns them off; the default 8 is the old 1 in 12. The cap
  (2 within 64 m of a player) still holds. Played: at 100, 40 s of night brought 55 enemy heroes and one zombie; at 0, none
  (20 zombies, 26 skeletons).
- **Sombra's hack shuts down turrets (owner):** Hotfix's hack and EMP now hack a Torbjörn's turret, an enemy hero's or an enemy
  player's, and a hacked turret stops firing for the hack (10 s, the game data's). Before, a turret counted as a living thing,
  so Hotfix tried to heal it. Played: an enemy turret fired 14 shots in 4 s at Sombra, none in the 4 s after her hack, and 13
  again once the hack was over.

## 2026-11-18: 0.3.117

- **Enemy heroes leave at daybreak (#46, the owner's choice):** they come with the night and now go once day is here, in a
  puff of smoke (checked once a second; a thunderstorm's dark keeps them, as it lets them spawn). One kept on purpose (a name
  tag, or summoned with persistence) stays. Played: at midnight an enemy Cassidy and a kept Widowmaker; three seconds after
  the time was set to day the Cassidy was gone and the Widowmaker still there.

## 2026-11-18: 0.3.116

- **A dead enemy's frags and rockets still burst (#46):** once an enemy Junkrat or Pharah died and was removed (a second
  later), their frags and rockets still in the air vanished without a blast. Reproduced: two frags out when Junkrat died, both
  gone within 2 s, no blast sound and no damage. Now each projectile remembers who fired it. Replayed: the same frags burst
  (two frag blasts and one on the terrain). Not measured: the damage of one landing after he's gone (the frags burst before a
  target could be placed on one), though the damage path doesn't ask whether the shooter is alive.

## 2026-11-18: 0.3.115

- **Held or hacked enemy heroes don't react (#46):** an enemy hero that's asleep, stunned, knocked down or hacked no longer
  Blinks (Tracer) or Combat Rolls (Cassidy) when hit. Reproduced: a hacked enemy Cassidy rolled when hit from 2 m. Replayed:
  no roll in three hacked rounds, and an unhacked one still rolled (rolls are rare in this test: a small sample, but the path
  is clear). A stunned one already stood still.
- **Dev only:** the harness's `cut sleep|stun|hack <seconds> near` holds or hacks the nearest mob, to test this on cue.

## 2026-11-18: 0.3.114

- **Enemy heroes on Peaceful (#46):** switching to Peaceful removed the zombies but left the enemy heroes, which went on
  shooting pets and villagers. Reproduced: an enemy Junkrat stayed and a villager beside him was down to 10 of 20. Now they go
  as zombies do, and `/summon` on Peaceful brings none. Replayed: the Junkrat was gone within 3 s and the villager untouched.
- **Enemy hitscan and player barriers (#46):** an enemy's shot stopped at a player's barrier but did the barrier no damage, so
  it held for ever. Reproduced: an enemy Cassidy firing at a Sigma barrier for 12 s left it at 650 of 650 (the Sigma behind it
  untouched; without the barrier he took 10 in 8 s). Now the barrier takes each shot (Cassidy, Widowmaker, Ashe and her Coach
  Gun, Tracer, Sojourn's charged shot), and a shot that hits nothing behind it stops there too. Replayed: 650 -> 370 -> 90, and
  then the barrier broke and the Sigma started taking hits.

## 2026-11-18: 0.3.113

- **Play of the Game on a dedicated server (#170):** a player in the air when the showing began (Pharah hovering) was kicked
  for flying 4 s into the replay ("Flying is not enabled on this server"). The server's floating check missed viewers once the
  replay had taken them out of the player list. Reproduced on a dedicated server (allow-flight off): Pharah hovering at y 68.6
  when the card appeared was kicked. Replayed on the fix: the same hover (y 69.8), the replay played through, and the showing
  ended normally.
- **A viewer who quits mid-replay (#170):** the others no longer wait 13-20 s for the timeout; the showing ends once nobody is
  left watching. Not played yet: it needs a server and two clients, more memory than the machine had free today.
- **Dev runs keep their temp files on E: (owner):** every dev client and server writes Java's temp files to the checkout's
  `run/tmp`, not C:'s temp folder. Seen in use on the dedicated server.

## 2026-11-18: 0.3.112

- **Play of the Game, a stale replay (#170):** a showing's replay starts when its recording finishes zipping; if that took
  longer than the intro and another showing had begun meanwhile (a watched highlight, then the dragon's Play of the Game),
  the old replay could start inside the new one. Each showing now starts only its own replay. Not reproduced: the zip would
  have to take over 5 s. Played after the change: a watched highlight and a full showing (`overcraft potg now`) both
  replayed and ended normally.

## 2026-11-18: 0.3.111

- **Play of the Game segments (#170):** the recording rolled to a new 5-minute segment even in the middle of a fight, and a
  play scored across the roll lost its start. The old segment, which no highlight used yet, was dropped, taking the play's
  first kills with it (seen at a roll at 11:35:49). Now the roll waits while anything has scored in the last 12 s, at most a
  minute past the 5. Played: kills every 3 s around a roll due at about 11:53:05; the next segment opened at 11:53:45, 13 s
  after the last kill. Not checked yet: watching a kept highlight from such a play to see that it's whole.

## 2026-11-18: 0.3.110

- **Replays keep their time of day (#170):** a highlight recorded at midnight replayed in daylight, because the time packets
  were held back from a watcher for the whole showing, the replay's own included. Now only the live world's are held back,
  during the card and intro. When the showing ends, the watcher gets the live world's time and weather again. Reproduced
  (`potg_night_live.png` vs `potg_night_replay.png`), then replayed: the replay is at night, and afterwards the world is back
  at noon.
- **No hero select after watching a highlight:** the replay engine logging the watcher back in counted as joining the world,
  so the hero select opened after every showing. The build before this change did the same (checked as a control). Now the
  login back from a showing isn't a join; a real join still opens the select.

## 2026-11-18: 0.3.109

- **Watching a highlight (POTG critique):** during a highlight's 5 s intro the watcher can't move, but the world runs on, and
  nothing protected them. Reproduced: a husk took the watcher from 20 to 8 health behind the intro screen. Now a player can't
  be hurt while watching (only /kill and the void still reach them), and the replay doesn't start for a watcher who died or
  left. Replayed: 20 health through the whole intro with a husk beside them; once the showing ended, the husk hit normally.
- **Changing hero with a full ult (POTG critique):** the drop in ult charge from a hero change counted as using the ult, worth
  150 Play of the Game points. Reproduced: a full-ult Kiriko changed to Cassidy and logged "+150 High Score (ult)" without
  using it. Now a hero change scores nothing, and a real Deadeye still logs its 150. Ult starts are now logged like the
  other scoring events.

## 2026-11-18: 0.3.108

- **D.Va's armor under Shield System (#168):** with the perk's 100 shields over her armor, a hit that broke the last shields and
  went on into the armor wasn't reduced at all. Now the part that reaches the armor is reduced by 7, as in Overwatch.
  Reproduced with 5 shields left: a 50 hit took all 50. On the fix it takes 43 (5 on the shields, 45 − 7 on the armor). A
  95 hit on full shields still takes 95, and a 50 hit fully on armor takes 43, as before.

## 2026-11-18: 0.3.107

- **End crystals (#169):** a hitscan shot passed through an end crystal, so only projectiles could pop one. Now the first
  crystal on a shot's line pops and the shot ends there, as an arrow does in Minecraft. If something the shooter can hurt is
  nearer, that takes the shot and the crystal is left alone. Reproduced: two Cassidy shots went through a crystal. With the
  fix, one Cassidy shot popped it, and Widowmaker's shot and Ashe's Coach Gun each popped one. A husk standing in front of a
  crystal took the shot (20 → 14.5) and the crystal stayed.
- **Healing Blossom (#169), checked:** no change needed. It goes through terrain when locked on, as the wiki says. An enemy
  Sigma barrier already stops it (`Barriers.intercept`), and a friendly barrier lets it through. Tested in the game.

## 2026-11-18: 0.3.106

- **Point-blank shots (#169):** a hitscan shot fired from inside a big mob's box (a large slime or magma cube, or a mob pressed
  into you) went straight through it. It now hits. Reproduced: three Cassidy shots from inside a big slime left it at 100;
  on the fix each took 11.2.

## 2026-11-18: 0.3.105

- **Hitscan against the Ender Dragon, from an independent critique:** every hitscan weapon (Cassidy, Tracer, Widowmaker,
  Sombra, Ashe, Illari, Sojourn, Juno, Brigitte's flail, D.Va) hit the dragon's whole 16 m wide box, so a shot through empty
  air beside it still hurt it, always at a quarter. Now only its parts take a shot (its head the whole hit, its body a quarter,
  as in Minecraft). Reproduced (three shots 7 m beside it: 2.4 each), replayed on a frozen dragon: beside it nothing, at its
  body 2.4 a shot. Three smaller findings are in #169.

## 2026-11-18: 0.3.104

- **Hero mode and plain Minecraft, after an independent critique** (checked on the fix in the game; not first reproduced on
  the old build):
  - Interact (F) in hero mode used the hidden held item: it could place the block, pour a lava bucket or throw an ender
    pearl. It now only opens doors, chests and the like, as an empty hand would (dirt in hand: nothing placed, the door opened).
  - The hero's own regeneration kept healing in Minecraft mode, even starving. Minecraft mode now heals as Minecraft does
    (food 8: health held at 12 for 10 s).
  - A safe landing (Juno always, others after a movement ability) also cancelled ender pearl and dripstone damage. Only real
    falls are excused now (Juno took the pearl's 5).

## 2026-11-18: 0.3.103

- **Perks, after an independent critique:**
  - After picking a perk in one world, picks in a newer world (or a server whose clock was behind) did nothing for hours: the
    menu opened but no click picked. Reproduced (a world at 97,221 ticks, then a new one at 284); fixed and replayed.
  - Tracer's Pulse Bomb gave perk progress for blowing up cows and villagers. It now counts only enemies (a cow: +0.002, the
    passive drift; a husk: +0.22).
  - Not reproduced in the game, fixed from the code: no level-up chime when switching to a hero who had a higher saved level,
    and coming back alive from the End no longer refills the hero as a respawn does.

## 2026-11-18: 0.3.102 (on main; general play at 2 GB: techniques/testing/runs/genplay_0102/run.md)

- **No ult charge for hurting your own side (#168):** with the friendly-fire hero option on, damage to allies (players on
  your side, pets, villagers) or to yourself filled your ultimate. It no longer does. Played: Cassidy killing an allied
  villager gained only her passive charge (+13.75 over 2.5 s), against +263.75 on a husk.

## 2026-11-18: 0.3.101

- **Damage core, from an independent critique (#167, not yet verified in the game):** Ashe's Coach Gun (and the enemy
  Ashe's) now lets armor take its 7 off each pellet, as Tracer's pistols and D.Va's cannons do, instead of once off the whole
  blast; Mercy's damage boost now earns her ult charge only when the boosted hit lands, at most what the target had left.

## 2026-11-18: 0.3.100

- **Hero select and rejoining, after an independent critique:** each reproduced in the game first, then replayed.
  - Picking a hero on a select screen left open over a death (a fall, a mob) brought the dead player back on the server while
    the death screen stayed up, and Respawn was then refused: stuck until relog. A pick while dead is now ignored.
  - The free pick you get on joining stayed usable anywhere until spent: Esc on the join screen, walk 2 km, press H, and the
    select opened. It now holds only where you joined, like the bed rule.
  - Rejoining refilled your health (left at 7, back at 20). You come back with what you left with.
  - Changing hero now ends an emote you were doing.

## 2026-11-18: 0.3.99

- **The communication wheel and loadout, after an independent critique:** each reproduced in the game first, then replayed.
  - Turning the wheel's page with a mouse button and letting go of T while still holding it also fired the weapon (Kiriko threw
    two kunai as her voice line played). The button now stays the wheel's until you let go of it.
  - A mouse button pressed just after T, before the wheel opened, opened it on the wrong page. It opens on Communications.
  - One broken entry in `overcraft-loadout.json` lost every choice after it (Kiriko's four emotes went back to Heroic alone), and
    the next change would have saved over them. Now only the broken entry is skipped.
  - A very quick tap of T now always sends "Good job!".
  - The server no longer plays an emote or a voice line from a player in Minecraft mode, dead or spectating, and starts an
    emote at most every half second.

## 2026-11-18: 0.3.98

- **Sprays, after an independent critique (#41):** each reproduced in the game first, then replayed on the fix.
  - An old spray left in a chunk you'd walked away from (or another dimension) survived your next spray: both were there when
    you came back. Now the older one goes when it loads.
  - A spray on the upper part of a fence or wall vanished half a second later. It stays now.
  - Sprays glowed at night and in caves. They're lit like the blocks around them.
  - A ceiling spray was upside down when you looked up at it. It reads upright.
  - Holding the key in a loop could put down a spray every packet: at most one every half second now, and none while dead or
    spectating. Pistons no longer push a spray off its wall. An empty loadout slot stays empty on the wheel.

## 2026-11-18: 0.3.97 (on main; general play at 2 GB: techniques/testing/runs/genplay_0397/run.md)

- **The last of the reload leaks (#166, from an independent critique):** caches of mesh flags and projectile and prop meshes
  kept the old models' meshes alive after every reload (pieces 448 -> 615 -> 629 over two reloads, reproduced); they're now
  cleared with the models, and the count holds (427 -> 422 -> 422). During a reload nothing loads on demand from the old,
  closing resources any more (it could reopen and lock a zip pack). A prop whose file fails to load no longer puts the
  weapons away for nothing. Played: Fox Cuddles' fox and Kiriko's kunai drawn after two reloads.

## 2026-11-18: 0.3.96 (on main with 0.3.97)

- **Animations' turns take half the memory (#166):** bone rotations, over half the animation data, are kept as 16-bit
  numbers (at most 0.004 degrees off). Live heap data with the full pack: 1.31 -> 1.20 GB, more room at the launcher's
  default 2 GB. Played: the aim sheet reads the same (21 frames, 35 to -44 degrees), Kiriko's run and Fox Cuddles look right.

## 2026-11-18: 0.3.95 (on main; general play at 2 GB: techniques/testing/runs/genplay_0395/run.md)

- **Reloads at 2 GB, the rest of it (#166):** a third reload in a row at the launcher's default 2 GB still ran out of memory
  while reading a hero's model file: each hero's file describes ~77,000 animation buffers in 35-52 MB of text, and it was
  read whole into memory first. Those two lists are now read as plain numbers as they stream in. Played at 2 GB: three
  reloads in a row passed (133 models, heap 1.35-1.48 GB), and heroes, enemy heroes, a turret and Purr's effects drew after.

## 2026-11-18: 0.3.94 (on main with 0.3.95)

- **A resource reload no longer runs out of memory (#166, found testing):** with the local pack and the Minecraft launcher's
  default 2 GB, F3+T (or changing a resource pack or the language) crashed with "Java heap space": the old models stayed
  loaded while the new ones were read. The old ones are now freed first (heroes draw as plain players for the reload's few
  seconds), and caches that kept freed models (first-person arms loaded again, shadow and effect meshes) let them go.
  Reproduced at 2 GB on 0.3.93; on the fix two reloads in a row passed with the model count and heap flat (131 models,
  ~1.3 GB), and Kiriko drew in first and third person after them.

## 2026-11-18: 0.3.93 (on main with 0.3.95)

- **Animations take less memory (#166):** a clip's bones share one copy of its key times, and a bone that holds still through
  a clip keeps one key instead of hundreds. The clips' arrays went from 800 to 581 MB, and a fresh client from 7.45 to 7.27
  GB. Animations sample the same: played Kiriko running, an emote, and her aim sheet (21 frames, 35 to -44 degrees, as before).

## 2026-11-18: 0.3.92 (on main; general play: techniques/testing/runs/genplay_0392/run.md)

- **The communication wheel's page buttons take a quick click (found in the general play):** with T held, a fast click of the
  right button (or left) sometimes left the wheel on its first page, so letting go sent "Need healing" instead of an emote.
  The wheel looked only at whether the button was held, and a click pressed and let go between two game ticks never shows
  held. It now also counts those clicks. Reproduced twice with a real click on 0.3.91, then played on the fix: the same click
  turned to EMOTES and Pod Pet played.

## 2026-11-18: 0.3.91

- **Emote props load when an emote first shows them (#166, step 2):** the 102 prop models (0.18 GiB of textures) are no
  longer read at start; up to 16 stay loaded, older ones are freed. Startup now reads 172 models instead of 316. The memory
  saved is small (a fresh client in a world: 7.52 -> 7.45 GB). Played: Kiriko's Pod Pet, its pod drawn beside her and her
  weapons put away, as before.

## 2026-11-18: 0.3.90

- **Less memory with the local asset pack (#166, step 1):** each hero's first-person arms now load when that hero is first
  shown in first person, instead of all 21 at start (about 0.86 GiB of textures, and only one is ever on screen). Two are kept
  (D.Va's mech and pilot arms swap back and forth); older ones are freed. A fresh client in a world went from 8.5 to 7.5 GB;
  after 21 loads in a row, switching through 8 heroes twice, it stayed at 8.3 GB (no leak: the second round added 0.01 GB).
  Played: Kiriko, Tracer, D.Va's cockpit, D.Va's pilot after an eject, and Kiriko again after hers was freed, each drawn in
  first person. Also frees the pure-black layer images that were skipped but never closed.

## 2026-11-18: 0.3.89

- **Widowmaker's Grappling Hook lets go of a Jetpack Cat's rope (#142):** a player on her Lifeline who grapples away now leaves
  the rope as the pull starts, as with every other movement ability (a hook that misses keeps you on it). Before, the rope held
  her back: she reached 7.9 m toward the wall instead of the wall at 13.7 m. Played with two clients
  (techniques/testing/runs/two_client_2026-11-18/run.md).
- **Two-client checks done:** Torbjörn's turret leaves an allied player alone (#146, closed), an ally sees Widowmaker's
  Infra-Sight (#138, closed), and a player carried by an enemy's Catnapper sees her rope (#142).

## 2026-11-17: 0.3.88 (on main; general play: techniques/testing/runs/genplay_0388/run.md)

- **Choose your sprays (#41):** the Voice Lines screen (Esc, Voice Lines) has a third tab, SPRAYS: pick one of the four
  wheel slots, then any of the hero's sprays in your asset pack. The Y tap sprays the UP slot; the wheel shows all four.
  Saved per hero with the voice lines and emotes. Played: Tracer's "pixel" put in LEFT, shown on the wheel's left, sprayed
  on a wall, still equipped after a restart (screenshots loadout_pixel.png, spray_wheel_loadout.png, spray_pixel_wall.png,
  loadout_sprays_title.png).

- **Sprays (#41):** tap Y to spray your hero's icon on the wall or floor in front of you; hold Y for a wheel of four of the
  hero's sprays, point at one and let go. One spray each: a new one, or switching hero, erases the last. The images are the
  hero's default sprays read from your own Overwatch install into the local asset pack
  (`py tools/build_asset_pack.py sprays` after `extract_sprays.py`); without them the hero's portrait stands in.

## 2026-11-17: 0.3.86

- **Four more enemy heroes at night (#46):** Ashe (aimed Viper shots at range, Coach Gun up close), Sojourn (Railgun bursts and
  a Charged Shot once her energy is high), Torbjörn (rivets and a turret he throws, which shoots you and your pets, never
  monsters) and Widowmaker (from 20-40 m, each shot after a 1.5 s aim you can see as a red line and dodge). Eight heroes now
  take turns replacing night spawns. Summon: /summon overcraft:enemy_ashe (sojourn, torbjorn, widowmaker).

## 2026-11-17: 0.3.85

- **The kill feed shows an enemy hero's portrait (#46)** when you kill one, as it does for players.

## 2026-11-17: 0.3.84

- **Enemy Pharahs show their jet flames (#46)** while they hover, as a player Pharah does.

## 2026-11-17: 0.3.83

- **Enemy heroes at night (#46):** now and then a zombie or skeleton that spawns at night comes as an enemy Tracer,
  Cassidy, Junkrat or Pharah instead: their own models, red names over their heads (only when you can see them), and a
  cut-down kit (Tracer's pistol bursts and Blink; Cassidy's revolver and roll; Junkrat's frags; Pharah's rockets while
  hovering). At most two near you. They hit a lot harder than skeletons, so watch out; kills give ult charge and show in
  the kill feed. Summon one with /summon overcraft:enemy_tracer (cassidy, junkrat, pharah).

## 2026-11-17: 0.3.82

- **Torbjörn's Anchor Bolts on stairs (#146):** a turret thrown at a staircase or a slab step now lands on the step instead of
  bolting sideways onto the half-block riser. Real walls and ceilings still take it.

## 2026-11-17: 0.3.81 (on main, test build 262)

- **Tracer fires on a quick click (found in the general play):** a fast tap of the left button sometimes fired nothing,
  because her pistols only looked at whether the button was held. A tap now fires a shot.
- **General play of the whole build** before main: every hero picked and fired, a heal, deaths and respawns, a rejoin, and
  plain Minecraft (mining, crafting, building, a chest, swimming). Record: techniques/testing/runs/genplay_0381/run.md.

## 2026-11-17: 0.3.80

- **D.Va's Boosters no longer cut out when Shift is held (#148):** a key held down repeats about 30 times a second after half a
  second, and each repeat counted as a new press, which ends Boosters. Held, it now flies its full 2 s; a second tap still ends
  it early, as in Overwatch. Every hero key works this way now: holding one is one press.

## 2026-11-17: 0.3.79

- **The last Minecraft particles are gone (#150):** Illari's Outburst, Sunburn, Solar Flare, and her pylon's heals, hits and
  breaking now draw her own effects; Torbjörn's turret breaking, D.Va's Light Gun hits and the Captive Sun in flight no longer
  use Minecraft's particles either.

## 2026-11-17: 0.3.78

- **Jetpack Cat, Catnapper (#142):** a carried mob now hangs on her rope and swings as she flies and turns, like a Lifeline
  tow, instead of being pinned to a point under her. A carried enemy player is held as before.

## 2026-11-17: 0.3.77

- **Sombra's Hotfix band (#85):** while Hotfix heals an ally, the heal still to come shows as a gold band on their health pips
  over their head, shrinking as it lands (from her data's Hotfix graph). It was the last missing piece of #85.

## 2026-11-17: 0.3.76

- **Torbjörn, Anchor Bolts (#146):** a turret thrown at a wall or a ceiling now sits on it as in Overwatch (sideways on a
  wall, upside down under a ceiling), turning to aim along it; if the block it's bolted to is mined or blown up it falls and
  lands. Before, it stood upright against the wall and stayed floating when its block went. It keeps its place through a
  chunk unloading. Hammer Time played too: +20 % with the hammer out, adding with Overload's +30 %.
- **Widowmaker's other two perks played (#138):** Widow's Bite pierces enemies at 150 when charged past 100 %; Sniper's
  Instinct doubles the charge for 2 s after a Grappling Hook pull. No change needed.

## 2026-11-17: 0.3.75 on next (not on main yet)

- **Widowmaker (#138):** pick her from the select screen. Widow's Kiss from the hip (14, 10 a second) and scoped on the right
  button (charges to 120 in 0.9 s, 5 rounds a shot, a slower walk); Grappling Hook (Shift) pulls her up and over ledges;
  Venom Mine (E) sticks, arms and poisons enemies for 125 over 5 s; Infra-Sight (Q) shows every enemy through walls to her
  and her side for 15 s; Sharpshooter, quick melee, four perks. Her model, gun, sounds and effects come from your install.
  Played with the real mouse and keys against husks, zombies and skeletons, by day and at night, in water and in a boat;
  picked on join, on rejoin, after a death and from H. Fixed from a critic's read and replayed: G during the mine's throw
  gave a free mine; holding the scoped shot fired once; the hook pulled her on into the air when its block was mined; the
  hook's cooldown stood still for half a second; E and Q worked in a boat; a mine whose block was mined hung in the air,
  then vanished; the jump out of a pull threw her about 13 m up.
  Perks played: Scoped Efficiency and Seeker Mine. Not tried yet: a second player, the Nether, her other two perks.

## 2026-11-17: 0.3.74 on next (not on main yet)

- **Ashe (#137):** pick her from the select screen. The Viper from the hip (35, spread building over sustained fire) and
  aimed down its sights on the right button (75, zoomed, slower walk); shell-by-shell reload; Coach Gun (Shift) blasts
  enemies back and launches her; Dynamite (E) lands, burns and goes off 2 s later or when shot; B.O.B. (Q) charges in,
  knocks enemies up and fires for 10 s, and mobs go after him; quick melee. Her perks: Remote Detonator, Double-Barreled,
  Viper's Sting, Airburst. Her model, Viper and Coach Gun, her sounds and voice, and her effects come from your install.
  Played: picked from the select screen, after a death and on rejoin; H to switch away and back; G out and back; every
  button against husks, zombies, skeletons and a drowned, in the day, at night and underwater; damage read against her
  numbers; two perks each tier. Fixed while playing: the held scope dropped the Viper to the hip; her sounds weren't in
  the pack. Fixed from a critic's read: hip spread never built up, the scoped shot cut other animations, G twice reset
  Double-Barreled's cooldown, and five smaller ones.
  Not tried yet: a second player seeing her, the Nether, boats, Airburst.

## 2026-11-17: 0.3.73 on next (not on main yet)

- **Junkrat's mine goes off when you click detonate mid-throw (#153):** a right click while the mine was still leaving his
  hand, or in its first 0.1 s, was lost. It's now held and sets the mine off the moment it can, cutting the throw's
  animation. Played: presses 0, 0.05, 0.12 and 0.2 s after the throw key all detonate (the old build missed the first two).
- **Torbjorn's turret looks like its level (#146):** at level 2 it showed the whole level-3 turret (missile pod, third
  barrel, shoulder plates). Now level 2 has two barrels and no pod; Overload with Overloaded Turret grows the level-3 parts
  and they go again when it ends. Played both.
- **A Minecraft-mode killing blow doesn't cancel the dragon's POTG (#161):** as you answered. Minecraft-mode kills still
  don't score, but the POTG is picked from everyone's plays whoever lands the blow. Played: G to Minecraft mode, final
  blow on the dragon, the POTG and its end screen showed.
- **End-phase music for the dragon (#45):** below a third of the dragon's health everyone hears Overwatch's overtime cue,
  its intro then its loop, quiet and rising as the dragon's health falls; the killing blow's VICTORY fades it out.
  Minecraft's own music holds while it plays. Played: starts on time, intro hands over to the loop, stops at VICTORY,
  POTG on the music's cue. Fixed while playing: a dragon removed without dying blocked the music for the next one.
- **Junkrat's frag hit size (#163):** its direct hit is 0.32 m around the frag. Played against a husk at 10 m at offsets
  on both sides: hits and misses match that radius.
- **The perk menu takes quick clicks:** a short click with Left Alt held picked nothing.
- **A movement ability lets go of Jetpack Cat's rope (#142):** Blink, Jump Jet, Combat Roll, Swift Step, Boosters and the
  other movement abilities end the tow. Played on two clients: towed as Tracer, Blink broke the rope and she dropped
  while the cat flew on.

## 2026-11-17: 0.3.72 on next (not on main yet)

- **Cassidy's, Pharah's and Junkrat's effects from their data (#150):** with these every hero's abilities draw their
  Overwatch effects instead of Minecraft's particles. Cassidy: his shot lines and muzzle, hits, Fan the Hammer's smoke,
  Silver Bullet's glow and bleed, Flashbang's flash and the hindered look, Combat Roll's dust, Deadeye's glint. Pharah: her
  rockets' trails and blasts, Concussive Blast (blue for her side, red for enemies), her hover jets, Jump Jet and Jet Dash,
  Barrage and Rocket Salvo. Junkrat: the frag's flight and burst, Concussion Mine, Steel Trap's snap and chain, RIP-Tire
  and its blast, Total Mayhem, Nitro. Played lightly (Cassidy's shots, hits and Flashbang; Pharah's rocket trail);
  the rest built and checked in code.

## 2026-11-17: 0.3.71 on next (not on main yet)

- **Torbjorn recalls his turret with Interact (F) (#146):** from his data; its cooldown 6 s, or 12 s if it was in combat.
- **Torbjorn's turret health on his HUD (#146).**
- **Illari's reticle widget (#144):** her beam's energy and her rifle's charge around the crosshair.

## 2026-11-17: 0.3.70 on next (not on main yet)

- **Illari's Captive Sun and reload sun from her data (#150):** the sun forming in her hand, held at her rifle once armed,
  the throw, the ball's glow in flight, its burst, Sunstruck's sun on the marked and its detonation; the small sun in her
  hand as she reloads; her rifle's gold shot line, muzzle star and hit. No more Minecraft flames and explosions.
- **Torbjorn's effects from his data (#150):** Overload's flames and smoke at his back vents; Molten Core's forge glow, the
  slag in flight and its lava floor (glowing lava blobs, embers, sparks) and burning enemies; his rivets' muzzle flashes,
  shots and hits; the turret's shots.
- **D.Va's sparks** (Self-Destruct, missiles) were never drawn: fixed.

## 2026-11-17: 0.3.69 on next (not on main yet)

- **Cassidy's Silver Bullet aims down sights (#164):** hold the right button: the view zooms to 40 degrees over 0.2 s, the
  mouse slows to 60%, he moves 20% slower, and the left button fires the Silver Bullet once fully raised. From his data
  (it binds no gun-raise pose, so the view is what changes).
- **Projectile sizes (#163):** Sigma's Hyperspheres and Illari's Captive Sun hit at their real radius (they hit at half);
  Pharah's Rocket Salvo mini-rockets are small (they had the full rocket's size). Checked every weapon against the wiki.
- **Illari's gold hair (#144):** drawn pale gold from her data, not white (rebuild the asset pack's colours).
- **Tracer's muzzle flash (#150):** small cyan flashes at her pistols each shot, from her data.

## 2026-11-17: 0.3.68 on next (not on main yet)

- **D.Va's Fusion Cannons hit endermen (#162):** her shots were an arrow's damage type, which an enderman dodges as a
  projectile. Now hitscan, as every other hitscan weapon already was.
- **Deadeye locks onto calm endermen (#162):** and calm piglins; a cow still doesn't take a lock, nor does Torbjorn's turret
  pick calm mobs.
- **/changehero alone opens the hero select (#165):** an operator's free pick from anywhere; /changehero <hero> [players]
  is unchanged.

## 2026-11-16: 0.3.67 on next (not on main yet)

- **Play of the Game follows the music (#161):** the owner: the intro, lineup and POTG waited for the dragon to fly back to
  the fountain and finish dying, while the music started at the killing blow, so they drifted apart. The POTG now starts
  on the music's own cue, 7.22 s after the blow, and VICTORY's track runs on into it as one track. Everyone online gets
  VICTORY and its music, wherever they are.
- **POTG music no longer cut by a change of dimension (#161):** Minecraft stops every sound when the level changes, which
  silenced the music when the POTG took a player elsewhere (the Nether). The music is kept through it; it stops with the
  end screen, on leaving the world, or ~12 s after VICTORY when no POTG follows.
- **No disconnect after a POTG:** a player near the dying dragon was dropped with "Network Protocol Error" when the world
  thawed (the client had lost the dragon's health bar during the replay). Found while testing; fixed.
- **POTG after an earlier POTG (#161):** each player keeps their top 5 highlights and their best since the last POTG, so a
  second dragon fight still has a play to show.
- **Every hero has a POTG intro (#161):** Sojourn, Sigma, D.Va, Lucio, Jetpack Cat, Mercy, Lifeweaver, Ana, Sombra,
  Brigitte and Juno got their highlight intro from the game data (rebuild the asset pack for them).
- **D.Va's Boosters past trees and corners (#148):** a trunk, a branch or a ledge her mech catches turns the flight aside
  (she slips up to her width round it) instead of stopping it dead; on a dedicated server the slip had been rejected
  ("moved wrongly") and she shook in place: now one move the server accepts. Played on a local dedicated server.
- **D.Va's Fusion Cannons and Boosters effects from her data (#150):** muzzle flashes and tracers; thruster flames and trails.
- Tested on a local dedicated server for the first time: Boosters, a whole POTG.

## 2026-11-16: 0.3.66 on next (not on main yet)

- **Tracer's Pulse Bomb, Blink and Recall from her data (#150):** they drew Minecraft's sparks, portal particles and
  explosion. From tools/reference/tracer-effects.md: the bomb's ribbon trail (0171) and glow pulses through its fuse, its
  blast 0153 (the 8-frame flipbook, the flare, 100 sparks at 9-10 m/s, a 2.5 m scorch); Blink's streak flash, flash and
  sparks (018F / 0190); Recall's flashes and in-drawn sparks where she leaves (00BA) and the glow and three rising rings
  where she lands (00BB). Played: Recall's landing on screen; the bomb's blast checked live (all its parts spawned at the
  fuse's end) but not caught clearly on a screenshot; Blink's 0.2 s flash not caught.

## 2026-11-16: 0.3.65

- **D.Va's Micro Missiles from her data (#150):** the owner: "dva rockets" were Minecraft's explosion and flame. Each missile
  now trails its own exhaust flame and grey smoke (1FA4, cyan for her side, orange for enemies), and bursts in her hit
  1FA5 (a 2 m ball, the fire flipbook, sparks). The trail starts 3 m from the camera: at her shoulders its glows hung as
  big pale squares over her own view (found playing). Played: a volley at a wall, from her view.

## 2026-11-16: 0.3.64

- **D.Va's mech first-person melee (#150):** the owner: "Dva does have a first person melee mech animation in game ... Its
  somewhere in the data." It is: her mech's 1P set 019B holds the melee alias D (tree 56B, a random pick of two clips,
  34E4 and 34E5, 0.8 s each, H), which our clip map had named "a13" and "aim" (read as aim pitch). Renamed melee /
  melee_2 in tools/clipmaps/dva_1p.txt (the pack's dva_1p.glb renamed with rename_glb_clips.py). Played: V twice, the right
  cannon swinging in, then the left across.
- **D.Va's Self-Destruct from her data (#150):** the owner: "explosive field around dva bomb" was Minecraft's. The
  warning field 1702 on the flying mech for its fuse (the flare growing 4 -> 10 m, sparks drawn in faster and faster, the
  1.8 m core pulsing, burst flares) and the blast 1703 (a 3 m flash sphere, the 7.9 m shock ring, 40 sparks, three smoke
  puffs, a 2 m scorch). Played: the field's teal glow and sparks, the blast's sphere on screen; the rest listed live.

## 2026-11-16: 0.3.63

- **D.Va's Defense Matrix is her own (#150):** the owner: "dva matrix" was Minecraft's. From her effects' data
  (tools/reference/dva-effects.md): while it's up, her field 2D61 along her aim, its seven hexagonal ring frames at
  0.35-9.5 m (0.75-2 m, fading with distance) and two pulse rings a second flying out at 9 m/s, teal for her side,
  orange-red for her enemies; each eaten projectile sends her absorb beam and flash (1506 / 1507). Played: the rings in
  first person, at night, around a skeleton. Not caught on screen: the absorb flash (0.3 s; the eat itself checked by its
  sound, three arrows, three absorbs).
- **D.Va's pilot's quick melee plays for others (#150):** her pilot names it by stance (melee_stand / melee_move*), so the
  action found no clip. Her mech's third-person swing and the pilot's first-person Light Gun swing already played.
  Her mech's first-person melee: the owner has seen it in Overwatch; not found yet in the five sets her clip maps read.
- **/changehero refuses a dead player:** a pick fills health, and on a dead player it brought them back on the server
  while their screen still said they'd died, so Respawn was refused (found testing). Played: "Kiriko is dead: change
  their hero once they respawn".

## 2026-11-16: 0.3.62

- **Tracer's bullets are her own (#150):** the owner: "tracer bullets are just minecraft particles". From her effects'
  data (tools/reference/tracer-effects.md, read offline 2026-11-16): each bullet draws her line 002C (Sombra's tracer
  masks, her blue LUT 0967 / enemy red CDAD), 0.03 m wide for 0.1 s, then the world hit's flash and a small mark, or the
  flash alone on a creature (her data's creature hit is empty). Played: firing at a wall and a zombie.
- Research notes for the rest of #150: tools/reference/tracer-effects.md (Pulse Bomb, Blink, Recall still to build) and
  tools/reference/dva-effects.md (Defense Matrix, Self-Destruct, Micro Missiles; her melee has no effect in the data, only
  animations).

## 2026-11-16: 0.3.61

- **The POTG intro no longer cuts the hero away (#155):** the owner: "the allowed field of rendering is WAY too shallow
  ... Kiriko is missing an arm, hair". Their recording: in the intro's first frames, Kiriko side-on, an arm and half
  her face missing. The intro hero is drawn as Minecraft draws a menu's entity: an orthographic picture with a depth of
  +-1000 px, about 1.6 m either side of her at the intro's size. Her depth is now halved there (invisible in an
  orthographic picture), doubling the room. Played: the intro's side-on opening caught on screen, whole.

## 2026-11-16: 0.3.60

- **The Play of the Game is the scorer's own first person (#155):** the owner: "No UI of the player. like, no hands, no
  animations, no cooldowns shown". As in Overwatch (the owner's clip): the scorer's hero arms with their actions, and
  their HUD (health, abilities, ult meter, ammo, crosshair, hit markers) under the banner and the card. The viewer is a
  spectator following the scorer, for whom Minecraft draws no first-person hands and no hotbar-slot HUD; both now draw
  from the scorer (their entity, their recorded hero sync). Played: three real dragon-kill POTGs as Kiriko, her arms,
  throws and HUD in every frame captured.
- The owner confirmed the three match-end sounds (the music, Athena's "Victory" and "Play of the game").

## 2026-11-16: 0.3.59

- **The real match-end music (#155):** the owner: "wrong music", "No Play of the game music". Neither our victory sting
  nor cue 5B1F plays under the owner's real Overwatch ending. Matching 57 extracted music banks against their clip
  found bank 69C1's track under the whole ending (VICTORY through the POTG). VICTORY and the POTG intro now each start it
  where that moment falls in it, so it plays on as one piece. Needs the asset pack rebuilt (the music's two files).
- **VICTORY's entrance (#155):** the owner: "there is like a blue flash and animation as it comes on the screen". From
  their clip, frame by frame: the white-blue flash, the white and gold rings opening out, the streak, the word pale then
  gold, the glint along it, about 0.6 s. Played slowed and on a real dragon kill.
- Not done yet (#155): the POTG replay without the scorer's hands and HUD.

## 2026-11-16: 0.3.58

- **Kiriko's climb goes straight up (#159):** the owner: "there should be no sideways movement. Once you attach to a
  wall, it is straight up." Reproduced: holding W+D+Space she slid 5 m along the wall while climbing (x -1.15 -> -6.06).
  On a wall her only level motion is now a hold against it. Played: x stayed -1.15 while she rose 8 m.
- **Deployables lie on their surface (#154):** Junkrat's trap and mine were drawn along the way they flew (the trap
  on its side, the mine tilted) and Illari's pylon stood straight up on a wall. Each now syncs the face it's on and is
  drawn with its own up along that face's normal, its base on the face. Played: the trap flat on grass, the mine flat
  on a wall, the pylon straight out of a wall.

## 2026-11-16: 0.3.57

- **D.Va's Boosters over real terrain (#148, again):** the owner on 0.3.55: "Dva is still having boosters cancelled".
  Reproduced in a generated desert: the first one-block rise stopped her 10 m in for the rest of the flight (the
  0.3.54 fix only stepped what she could walk up). Boosters now lift her over a rise of up to a block
  (`DvaStats.BOOSTERS_CURB` 1.05, ours). Played the same spot: up two rises and on to a tall cliff (a real wall); the
  other way, the full 23.8 m over the dunes, three blocks up.

## 2026-11-16: 0.3.56

From the owner's 0.3.55 playtest (issues #151-#160 filed from their notes).
- **Tracer's Blink over a bump (#152):** a Blink whose path went up over something and down again (a one-block bump)
  put her back where she started: her client moved her along the path, Minecraft's server replayed the move as one
  straight sweep, hit the bump and logged "moved wrongly". A move that can be a Blink now gets Minecraft's own impulse
  grace (a wind charge's). Played: over a bump she lands 7.5 m on (z 1.5 -> 9.0); before, she stayed at 1.5. A Blink
  straight at a wall stops at it (z 3.7) and a diagonal one slides along it, as before.
- **Juno hits endermen (#158):** her Mediblaster used the arrow damage type, which an enderman dodges; it now uses the
  hitscan type (as Ana's and Sombra's). Played: an enderman 8 m off went 40 -> 25.6 health and stayed put.
- **No camera tilt on a hit in hero mode (#160).** Played: a hit in hero mode, the horizon stays level. Minecraft mode
  keeps it (not caught on a screenshot: it peaks 0.08 s in).
- **Your own projectile isn't drawn at your eye (#151):** the server launches the kunai (and every hero projectile) from
  the eye, so its first frame was the model inside the camera; now it isn't drawn in first person until it's 3.5 m out
  or two ticks old (Minecraft's old thrown-item rule). Not reproduced on the old build: one frame is too short for
  screenshots; two throws on the new build showed no oversized kunai.
- **/changehero <hero> [players] (#156):** an operator's hero change, anywhere. **/perks [players] [level]** and
  **/perks reset [players] (#157):** the perk level (3 by default; reset: 1, nothing picked). Played: both typed in
  chat, /changehero 22 m from spawn.
- Not reproduced: Junkrat's second mine (#153; both mines detonated each time, the detonate pressed right after the
  throw). Asked the owner: Kiriko's climb (#159).

## 2026-11-15: 0.3.55

- **A mob's hit no longer throws a hero 3 m (#143):** a husk hit Kiriko in hero mode 3.3 m back a hit (19 m in six hits);
  the same husk hit a plain Minecraft player 1.0 m a hit (7.3 m in seven). Minecraft's push lifts 0.4 blocks a tick, sized
  for its own gravity; under Overwatch's lighter gravity the hero stayed up about twice as long at full sideways speed.
  Minecraft's own pushes (mobs, arrows) now reach a hero in hero play at 0.55 (`Combat.MINECRAFT_PUSH_ON_HERO`, ours), which
  gives back Minecraft's hop and distance. A hero's own pushes (quick melee, abilities) are unchanged.

## 2026-11-15: 0.3.54

- **D.Va's Boosters stopped by any rise (#148):** the owner: "Dva's boosters keep getting cancelled after just like a second or
  two". The flight always ran its 2 s (a tap, Shift held, firing, Defense Matrix, Micro Missiles: all 2 s, about 24 m); what cut
  it short was the ground: Minecraft steps an entity up only when it's on the ground or moving down into it, and a level flight
  is neither, so even a half slab held her still for the rest of the flight (z 134.30 from 1.3 s on). Along the ground she now
  steps up what she'd walk up (0.6 m): over a slab row she went from y -60 to -59.5 and on at full speed. A full block stays a
  wall (dva.md step 6): she stopped at it (z 29.30) for the rest of her 2 s.
- **Junkrat's mine detonation cuts a reload (#147):** the owner: "detonating junkrat mines should cancel everything like soj
  railgun". Before: a detonation 0.25 s into a reload let it run on to full (ammo 1 -> 5). Now it's cut as Sojourn's Charged
  Shot cuts hers: the magazine keeps what it has (3 stayed 3), and his reload's look and sound stop. A reload with no detonation
  still runs to full.
- Played with real keys (dev client, flat world): D.Va picked from the select screen, Shift tapped and held, into a wall, a
  slab row and a stone row; Junkrat's frags, R, Shift's mine and the right button. Not tried: slopes in a survival world, water,
  a second player watching Junkrat's cut reload (their client gets no cut yet: the message goes to him alone).
- **#145 (select screen on Kiriko after a rejoin) not reproduced:** two Save and Leave rejoins as Junkrat, one with the hero
  sync held back 500 ms, both came back on Junkrat, chosen. What was tried is on the issue.

## 2026-11-15: 0.3.53

- **The 0.3.32 playtest's side-by-side work, merged at last (#149):** `fix/side-by-side` (24 commits, 2026-11-05) went into the
  0.3.32 playtest build but never into `next`, so every build since lacked it. The owner noticed Ana's scope: "0.3.32 used that
  right asset". Back now: Ana's scope art (the blue wash and the frame's line art, `AnaScopeArt`), Sombra's stealth (the
  screen's tint, the INVISIBLE timer bar, her stealthed arms and pistol), Juno's lock HUD (marks, chevrons, arc timer, prompts)
  and her pods' glass, a blocked ability box as a general state, and Sombra's beacon and Ana's darts and grenade as their own
  models. One doc conflict (techniques/hud/reticle.md), both sides kept.
- Seen with real keys on a fresh world: Ana scoped (`ana_scope_sbs2.png`), Sombra's stealth after Translocator, Juno's
  torpedo lock on a husk (`juno_lock_sbs.png`). Not replayed: the rest of the 24 commits one by one.
- **The asset zip refuses a pack with missing sounds:** 0.3.50's zip had only Ana's and Brigitte's sounds (680 of 9421), so
  no other hero had voice lines; the zip step now stops when sounds.json names a file the pack lacks.

## 2026-11-14: 0.3.52

- **Torbjörn (#136), his whole kit:** Rivet Gun (rivets and the close-range alt fire), Forge Hammer (weapon 2: 70 a
  swing, repairs his turret, reloads the gun after 2 s out), Deploy Turret (Shift; level 2, enemies only, never
  villagers, cows or golems), Overload (E), Molten Core (Q), the Specialist sub-role and his four perks. Numbers from
  the patch notes, the wiki and his game data; each says where it came from in `TorbjornStats`.
- A critic's round fixed: Molten Core's damage charging his ult, the hammer not reloading the gun, swapping back to the
  gun while holding a hammer swing, redeploying the turret mid-fight, the Overloaded Turret perk staying on through
  his death, the turret ring on the HUD, the hammer's hit timing, and his size on the select screen.
- Played with real keys on the merged branch (fresh flat world): picked from the select screen with the arrow keys; a
  rivet to a husk's head took it 20 → 9.0 (about 138); Shift's turret killed a husk and left a villager (20) and a cow
  (10) alone; 13 rivets, 2.4 s with the hammer out, back to 18; holding a hammer swing and pressing 1 brought the gun
  out; Molten Core (Q, held fire) killed two husks and the ult charge only grew by its slow trickle (57 → 81 in 4 s);
  Overload showed 400 health, and G cleared the extra (absorption 0); back on G, 300.
- Still open: no turret recall on Interact, no turret health widget, rivets and slag drawn as Minecraft items, the
  turret's level-3 pods showing at level 2. Not played by hand: Hammer Time, Anchor Bolts, water, slopes, night, a
  second player.

## 2026-11-14: 0.3.51

- **Illari (#135), the whole current kit:** Solar Rifle (charged shots 25-75, 14 rounds), the healing beam on the right
  button, Outburst, Healing Pylon, Captive Sun and Sunstruck, and Survivor (Outburst starts her regeneration; the
  Support role passive was removed on 2026-02-10). Numbers from Blizzard's 2026-11-03 patch, then the wiki and her data;
  each cites its source in `IllariStats`. Her right button is the beam of the live game, not the pre-release healing shot.
- A critic's round fixed: her own pylon stopping her shots, the ball's damage counting toward Sunstruck, the ball bursting
  on the first enemy (it passes through), the pylon's cooldown frozen while it stands, Outburst's launch speed and push,
  the pylon hum outliving the pylon, a second Captive Sun cancelling a mark, the HUD's pylon cooldown, her select pose.
- Played with real keys: picked from the select screen (arrow keys and Enter); a full-charge headshot 20 -> 11.1 on a husk
  (about 111 of 112.5); a shot through her own pylon landed (20 -> 14.1); the beam took a villager 8 -> 19.5 in about a
  second (held through the harness: the desktop tool can't hold the right button); E's pylon healed it to full in 3 s
  with its cooldown running; Shift launched her and hit a husk for 24; Q, a click for the ball (both husks 20 -> 16),
  then two shots: both husks died to Sunstruck. Not played: water, the Nether, perks, a second player.
- Still open: her hair lock renders white (its material has no colour image); her effects are vanilla particles; no
  reticle widget.

## 2026-11-14: 0.3.50

- **Neutral mobs take abilities (#99, the owner's call):** cows, sheep, calm piglins, calm endermen, armor stands and
  the like now take area abilities too (blasts, waves, fields), not only aimed shots: "A cow is nuetral but you should
  still be able to kill it". Lock-ons (Deadeye, Juno's torpedoes) still pick only enemies (`Allies.lockOn`), and
  neutral mobs still give no ult charge, energy or On Fire. Iron and snow golems stay allies (one that turns on the
  hero is an enemy while it fights them).
- **Respawn (#111, the owner's call):** full health and no spawn protection, which is what the game already did.
- Played with real keys (Junkrat's Shift and right-click, Cassidy's Q): a Concussion Mine 1.5 m from a cow, a calm
  piglin and a husk took them from 10 to 0.5, 16 to 9.3 and 20 to 13.3; one at an iron golem's feet left it at 74 of
  74, unmoved. Deadeye with all four in view locked only the husk (`run/screenshots/r99_deadeye3.png`). Not played: the
  other heroes' area abilities on neutral mobs, a calm enderman, an armor stand, the old build side by side.

## 2026-11-14: 0.3.49

- **Jetpack Cat's Lifeline icon for allies (#85):** while she seeks someone to tow, her allies see the Lifeline icon
  over her (from the data's 0BA3 widget, the look ours); not shown to her, to enemies, or while she tows. Seen with two
  clients (the harness's second client as the ally); not played by hand with a second real player.
- **Two-client checks (#115, #89):** Lúcio's wall ride and Lifeline's rope, seen by a second player, were right; no code
  change. The rope's leftovers are #142. Run record: `techniques/testing/runs/two_client_2026-11-14/run.md`.
- **#141 (Jetpack Cat's portrait "doesn't select her") is the clicks, not her card:** with real-cursor clicks and a
  temporary log in `HeroSelectScreen.mouseClicked`, every click that reached the screen picked the portrait under it,
  her lower-right corner included (GUI 233,199 → JETPACK_CAT). The clicks that did nothing never reached the screen at
  all, on Mercy's portrait as much as hers, at a steady 90-119 fps: the desktop-control tool's clicks get lost in this
  game (as with #131). A click on her portrait from Kiriko's, and from Lúcio's on her left half, picked her each time.

## 2026-11-14: 0.3.48

- **World widgets at the crosshair's level (#85):** Brigitte sees her Repair Pack's icon over each ally it heals, with a
  ring that empties as the heal runs out (up to two); Sombra sees her Hotfix icon over each ally it heals; Mercy sees
  the dead one's portrait over the soul her Resurrect would take, with the key under it. Which and when from the data,
  the look ours. Everything else in #85's list was already drawn. Still missing: Jetpack Cat's icon over her for
  allies (needs a second player), Hotfix's band on an ally's health bar (we draw no ally health bars).
- **Tracer's body glow (#91):** her chronal accelerator and boot lines glow; her body's glow mask sits on the
  model's second UV set, which the glow tool now reads for her (opt-in per material: the other heroes' glows were
  already right). Her goggle lens glows faintly too. Needs the asset pack's glows rebuilt.
- Played with real mouse and keys: Tracer picked on the select screen at midnight, front view: the accelerator lit,
  the rest of her dark; Brigitte's real E on a hurt villager: the icon with a part-full ring over it, gone 2.3 s later
  with the heal done. Not played by hand: Sombra's and Mercy's widgets (the builder's harness play only), a second
  player, other skins.

## 2026-11-14: 0.3.47

- **Life Grip pulls allies out of tethers and gravity (#124):** a gripped ally leaves Catnapper's carry, Gravitic Flux's
  lift (no slam), Junkrat's Steel Trap (the trap is removed), and Hyper Strike's float; knock-downs stay. Sources: the
  owner, and the wiki's status-effect and hero pages.
- **Rally's armor on Brigitte (#125):** she already had Rally's 100 armor; when Rally ended, the leftover was taken
  off her own armor too. Now only the bonus goes.
- **Third-person aim for the newer heroes (#95):** each hero's own aim sheet is used, re-picked on a hero switch, and
  the MEKA's cannons follow the aim.
- **Weapon parts (#91):** D.Va's magazine in her reloads; Junkrat's Concussion Mine in his left hand, not while one
  of his is out. Glow tables for Pharah, Cassidy, Junkrat and Tracer's weapon.
- **No hitch on an effect's first use (#128):** each hero's effect art is made ahead, a few textures a frame, after the
  pick (or under the select screen for art drawn the moment a hero is picked). The longest first-use frames dropped
  from 70–543 ms to 35–127 ms across the eleven heroes with effect art. A few first uses are still slow for other
  reasons (Mercy's beam, Ana's scope, Brigitte's flail, Jetpack Cat's Lifeline, Sombra's Translocator).
- Played with real mouse and keys in a fresh flat world: Junkrat picked on the select screen, Shift threw a mine (his
  hand empty while it was out; count 1), right-click set it off (the mine back in his left hand), F5 views; looking up
  and down in third person (his body follows the aim); Kiriko from the H menu, her first Ofuda, Kunai and Suzu
  made no effect art on first use (no first-use log line); Lifeweaver's real E on a blue bot in a red bot's Steel
  Trap: trap gone, root off, healed 12 -> 20. Not seen: the pull itself (a dev bot has no client to move it; the
  builder played the pull with the real client as the ally), Rally with real keys, 60+ fps, a second player.

## 2026-11-13: 0.3.46

- **Jetpack Cat's Catnapper from the ground (#139):** it ended at once, because the server's onGround was already
  true. She now dives along the ground to the spot, as her data has it (real keys: 9.2 m to the spot). The path is
  laid out at the dive's start, she's placed on the spot on arrival, and a wall in the way ends it (ours). A spot
  picked on a tall wall's face no longer has her climb it.
- **One sleeper waking no longer stops every bed sound nearby (#123):** the stop goes only to listeners no other
  sleeper's bed reaches.
- **Crosshair widgets for the newer heroes (#85):** D.Va's Defense Matrix meter, Boosters' timer and cancel prompt,
  and her Self-Destruct warning; Tracer's Blink pips; Cassidy's Deadeye timer and prompt; Junkrat's RIP-Tire timer
  and detonate prompt, and his mine's and trap's icons. Which widget and when come from the data; the look and
  place are ours. Pharah's fuel arc is ours: her data has nothing at the crosshair.
- Filed: #141. Clicks from my input tool didn't select Jetpack Cat on the select screen; needs a real-mouse check.

## 2026-11-13: 0.3.45

- **Fixed a server crash (#140):** a player removed without a disconnect, such as a dev bot, left their Play of the Game
  recorder running with nobody behind it, and it crashed the server at its next save (up to 5 minutes later). The
  recorder now closes for anyone no longer in the game.
- **Kiriko's Protection Suzu clears Cassidy's Flashbang hinder** (#119, #117 and #121 were otherwise done in polish 4).
  Junkrat's Steel Trap root stays, as in the data and the wiki.
- Triaged every open issue against next: 20 closed with their evidence (13 fixed bugs, 7 hero issues for heroes in
  the game). #110 (Sojourn's headshots on pierced targets) played again and closed: the rules work fixed it.
- Played with the harness's keys. The real-key check of Suzu against a Flashbang was inconclusive: the Flashbang never
  landed.

## 2026-11-13: 0.3.44

- **A hero's own pushes reach their own screen (#109).** Pushes on other players already did. These used the server's
  speed or `needsSync`, which a player's own client never hears:
  - Lúcio's Sound Barrier leap, which dropped him from 5.5 to 0.64 m/s as he left the ground; he now keeps his speed
    (real keys: 5.3 m/s in the air, rising 1 m);
  - D.Va's eject, Call Mech's stop and the mech's arrival;
  - Sigma's Gravitic Flux;
  - Jetpack Cat's Catnapper landing.
- **Rally's shockwave (#120, #122):** checked and closed. It skips the target the bash hit (70, not 140), and walls and
  barriers stop it. The fix came with polish 4; this round gave it one centre for both tests.
- **Mercy's Guardian Angel from water, lava, ladders, vines, scaffolding and bubble columns (#127):** checked and
  closed. Polish 4 fixed it.
- Filed while testing: #139 (Catnapper from the ground doesn't dive) and #140 (a Play of the Game recorder crash after
  bots join and leave).

## 2026-11-13: 0.3.43

- **D.Va's Call Mech (#134):** her hands now close on the landed mech's cockpit rim. The climb was placed 0.79 m short
  (the data puts her 1.27 m behind the mech; the clip's camera starts 2.06 m behind its own origin). The fade is
  fully black at 1.35 s, before the camera reaches the mech's shell (measured from the clips; the timing is ours).
- **Pain lines (#129)** follow the data's rule: a hero's grunt is a voice line with its 1-2.5 s cooldown and one line at
  a time, not Minecraft's hurt sound on every hit. D.Va's Micro Missiles went from 36 grunts in a second to 1.
- **Barriers (#104, #83 already held; seven more fixed):**
  - Pharah's Concussive Blast and Cassidy's Flashbang no longer reach through Brigitte's barrier.
  - D.Va's Boosters pass as melee, as in Overwatch.
  - Sojourn's Disruptor field pierces barriers, as in Overwatch.
  - Local Anesthetic's and Silver Bullet's damage over time keeps ticking behind a barrier.
  - Total Mayhem bombs fly through barriers, and their blasts are still blocked.
  - Junkrat's mine and trap stop at a barrier once, then pass.
- **Respawn health (#111) investigated:** every respawn is at full health. The low readings were mobs on the
  spawnpoint (Minecraft has no spawn protection). Left open for one decision.

## 2026-11-13: 0.3.42

- **D.Va's Self-Destruct (#132)** plays her own animation from the game data: the mech crouches, opens and curls up
  before the blast. Her eject animation now plays at the cast too.
- **D.Va's Call Mech in first person (#133)**, as the owner described it from Overwatch: the view stays on the pilot,
  she climbs into the landing mech with her own first-person clip, a brief black fade (its timing ours: the data has
  none we could read), then the mech's view and HUD. No second pilot: the empty mech (the call's drop, the
  Self-Destruct mech, the wreck) no longer shows the pilot built into its model. Others still see her run and dive in.
- Fixed with it: a call cut short by a change of dimension dropped her into the void; the climb camera stays out of
  walls and ledges.
- Played by the builder, a critic, the fixer and the coordinator's real-input pass.

## 2026-11-13: 0.3.41

- **Junkrat (#73)**, the whole kit with his game data's numbers (build 154088; his last live change, 2026-09-08, is
  already in the data):
  - Frag Launcher: 45 direct + 80 splash, 5 frags, bounces, no damage to himself;
  - Concussion Mine (Shift, 2 charges): 120 → 55, launches him and enemies, set off with the right button;
  - Steel Trap (E): 100 damage and a 2.5 s root; RIP-Tire (Q): drive it 10 s, 600 → 50 blast, climbs walls and jumps;
  - Total Mayhem (bombs when he dies), Specialist (his sub-role passive), four perks, quick melee, HUD.
  - Models, voice and emotes come from the player's own install, as for every hero. His third-person launcher doesn't
    show yet.
- Fixed in his critic's round: a RIP-Tire cast in the air hung his body there for 10 s (it falls now, and the fall
  counts); Steel Trap didn't hold baby mobs or Jump Boost; a frag burst during any long fall cancelled its damage (Pharah's
  rockets had the same hole, fixed too); a dimension change during the tire stopped his ult charging; his mine and trap
  stayed marked out after a respawn in another dimension.
- Played by his builder, a critic, the fixer and the coordinator's real-input pass
  (`techniques/testing/runs/junkrat/real_keys_24d22a1.md`).

## 2026-11-13: 0.3.40

- **Cassidy (#72)**, the whole kit with his game data's numbers (build 154088; his last live change, 2026-08-11, is older):
  - Peacekeeper: 70 a shot (x2 on the head), 6 rounds; Fan the Hammer (right button);
  - Combat Roll (Shift): 6 m, reloads, 50 % less damage during it; Flashbang (E): 75 and a 1.2 s hinder (his live kit
    since 2024-06-20, not Magnetic Grenade);
  - Deadeye (Q): locks every enemy in sight, 150 a second then 300, a skull when the shot would kill (armor counted);
  - Sharpshooter (his sub-role passive), four perks, quick melee, HUD.
  - Models, voice and emotes come from the player's own install, as for every hero.
- Fixed in his critic's round: Combat Roll's client and server could disagree (a free roll, or a spent one that didn't
  move him); Deadeye fired at nothing and spent the ult; its skull ignored armor; he could jump and melee in Deadeye;
  his shots on the dragon's head did a quarter; Flashbang burst late.
- Played by his builder, a critic, the fixer and the coordinator's real-input pass
  (`techniques/testing/runs/cassidy/real_keys_633b3c4.md`).
- Not yet: his real visual effects, Deadeye's first-person clips (left out: they filled the view), a second player, a
  Workshop recording of his movement.

## 2026-11-12: 0.3.39 on next (not on main yet)

- **Every hero (#130), matched to the owner's Workshop recordings:** letting go of the keys stops a hero a little sooner
  (as Overwatch's), and the jump rises with Overwatch's gravity (same 0.98 m top and 0.67 s in the air).
- **D.Va:** Boosters throw what they hit away from her (towards it), not along her look; ejecting adds its push to the
  speed she had.
- **Pharah:** the hover climbs at 4.66 m/s and eases into it, starting 0.2 s after a press from the ground; her jets give
  no lift without Space held; Barrage in the air holds her up and drifts her slowly (Space up, Crouch down); Jet Dash
  keeps some of her speed; Concussive Blast's cooldown starts after its cast.
- **Play of the Game:** a blaze rod or ender pearl scores only as the blaze's or enderman's drop, on its first pickup
  (owner, 2026-11-12); calm endermen's kills count (owner's call).
- Played with real input: `techniques/testing/runs/batch_1112/real_keys.md`. Still open: Pharah's fuel refill and whether
  Concussive cancels a reload (need a recording); D.Va's 2-health drop after eject (not reproduced).

## 2026-11-12: 0.3.38 on next (not on main yet)

- **Tracer (#71)**, the whole kit with her game data's numbers and the owner's Workshop recording:
  - Pulse Pistols: 40 rounds in a second, 5.75 a bullet, falloff 10 to 20 m, a 1 s reload;
  - Blink (Shift): 3 charges of 7.5 m, back one every 3 s; follows the ground up stairs and slopes, slides along walls;
  - Recall (E): back to where she was 3 s ago with that health and full ammo, 12 s cooldown;
  - Pulse Bomb (Q): sticks, 350 at the centre; Flanker (+50 from a potion of Healing, our stand-in for a health pack);
    four perks, quick melee, HUD.
  - Models, voice and emotes come from the player's own install, as for every hero.
- Fixed in her critic's round: Blink stopped moving her after a few single Blinks but still spent the charge; Recall
  after a dimension change sent her to the old dimension's coordinates; Blink stopped 1.5 m up any stairs; no wall
  slide; a lingering Healing cloud counted as endless health packs; a bomb outlived G.
- Played by her builder, a critic, the fixer, and the coordinator's real-input pass
  (`techniques/testing/runs/tracer/real_keys_060766e.md`).
- Not yet: her real visual effects (stand-in particles), Blink's first-person animation, emote sounds, a second player;
  the bomb's fall (30 m/s², a medium-confidence data reading) needs an Overwatch side-by-side.

## 2026-11-12: 0.3.37 on next (not on main yet)

- **Play of the Game scoring, the owner's values:** progress toward beating the game now scores, from one table
  (`PotgValues`): blaze +750 over its health, enderman +500, wither skeleton about 1.4 zombies, elder guardian +1000,
  the Wither +2000; a blaze rod 250, an ender pearl 150; each End crystal 400; each eye placed in a portal frame 100,
  the one that opens the portal 200; the first trip to the Nether 500 and to the End 1000 (once per player, kept
  across restarts). Only heroes in hero mode score; nothing after G.
- Played by its builder (every value) and the coordinator with real input (`techniques/potg/runs_scoring/real_keys_47b6490.md`).
- **Every hero:** Pharah's rockets, D.Va's missiles and Self-Destruct, and Sigma's spheres and rock no longer hurt players
  more on Hard (or differently on Easy): Minecraft scaled every explosion by the difficulty. Played: Pharah's own rocket
  on Hard took 30 before, 20 now.
- Open for the owner: a calm enderman killed in one hit now scores (it counted as a bystander); your own dropped items
  score again when picked back up.

## 2026-11-11: 0.3.36 on next (not on main yet)

- **Pharah (#70)**, the whole kit with the game data's numbers (build 154088; her last live change, 2026-08-11, is older):
  - Rocket Launcher: 6 rockets, 40 direct + 80 splash, 25 % to herself, rocket jumps;
  - Jump Jet (Shift), Jet Dash (right button), Concussive Blast (E), Hover Jets (hold Space, 100 fuel, overfuel), Barrage (Q);
  - Recon (her sub-role passive), four perks, quick melee, HUD with a fuel band.
  - Models, voice, emotes and her Play of the Game intro come from the player's own install, as for every hero.
- Falls don't hurt while her jets, hover or her own blasts land her; G drops that, and the rest of the fall is Minecraft's.
- Fixed in her critic's round: the hover kept running asleep or stunned; Space on a ladder, a boat, a horse or in lava
  drained her fuel.
- **Every hero:** joining a world in mid-air in hero mode no longer hurts on the landing.
- Played by her builder, a critic, the fixer, and the coordinator's real-input pass (`techniques/testing/runs/pharah/real_keys_11884de.md`).
- Not yet:
  - stand-in particles for her effects, silent emotes;
  - a second player (Recon, knockback, sounds as others hear them);
  - Barrage started in the air: she falls unless Space is held (the patch notes and the wiki disagree; needs an Overwatch side-by-side).
- Still as before: every cooldown resets when a player rejoins (all heroes).

## 2026-11-11: 0.3.35 on next (not on main yet)

- **Play of the Game (#44)** after the dragon's death, recreated from the owner's real clip:
  - the team lineup;
  - the hero's highlight intro: Kiriko's from the game data; other heroes their select-screen pose for now;
  - the left-stacked title, then the cut to white;
  - the replay from the scorer's eyes, with the top band and a player card (portrait, name, most-played heroes in this world);
  - the cut to black, and an end screen of the players' cards against the mobs that did most to players (the dragon always).
- The best play of the whole run is shown to everyone, from any dimension. The world is paused, and there is no skipping.
- Replays run on a vendored copy of Arcade's replay engine (ServerReplay's, MIT, Kotlin): **the mod now needs fabric-language-kotlin**.
- Disk is bounded: each player keeps their current 5-minute segment plus their kept plays.
- **Highlights**: each player's top 5 plays, kept with the world.
  - The K key (or hero mode's Esc menu) lists them once the world's dragon has died.
  - Picking one plays it for that player alone, opening with the hero's intro.
- Scoring values are ours and placeholders (`PotgValues`); the owner tunes them.
- Played by two-client LAN passes, a critic's round, and the coordinator's real-input pass (`techniques/potg/runs_look/real_keys_0f659e4.md`).
- Not yet:
  - the hero's first-person hands, weapon and HUD inside the replay (her kunai don't show);
  - intros for heroes other than Kiriko;
  - a dedicated server.
- A flat disc seen once in an overworld replay is unexplained.

## 2026-11-11: 0.3.34 on next (not on main yet)

- **D.Va (#69)**, the second tank and the first hero with two bodies: the MEKA (Fusion Cannons, Defense Matrix, Boosters,
  Micro Missiles, Self-Destruct) and the pilot (Light Gun, Call Mech), the wreck and the eject, the Initiator sub-role, her
  four perks, her voice, her sound effects and her 15 emotes from the game data, the canopy as glass. Numbers from the
  data, Blizzard's notes and the wiki, each cited in `DvaStats`; Self-Destruct's minimum follows the wiki's 100 over the
  data's 50. Played by harness keys throughout, a two-client pass, a critic's round, and the coordinator's real-input pass
  (`techniques/testing/runs/dva/real_keys_09a6f4c.md`), which found Micro Missiles aiming past the target (fixed).
- Not yet: her 111 visual effects, her firing and Defense Matrix clips, footsteps of her own, the holograms' pink, an
  Overwatch side by side. Unexplained, not reproduced: 658/675 on the HUD after G back once; the pilot losing 25 once after
  an eject. Every hero hit plays a pain line: #129.

## 2026-11-10: 0.3.33 on next (not on main yet)

polish-3, polish-4, the railgun (#126) and the Overwatch watcher merged into `next` as 0.3.33 (0.3.32 was the playtest
zip of 2026-11-05). The network packets changed shape: a 0.3.33 client needs a 0.3.33 server. Played by real keys before
the merge: [real_keys_0b027dd](techniques/testing/runs/integrate_2026-11/real_keys_0b027dd.md), and what wasn't.
- Pressing G mid-fall makes you Steve when you land: Minecraft's fall damage, whatever ability was landing you (owner,
  2026-11-10). A fall begun in Minecraft mode stays Minecraft's if G comes on before the ground.

### On fix/railgun-crisp (built on fix/polish-4)
- Sojourn's Charged Shot fires on the press and outranks everything but its recovery, Overclock's cast and a stun or sleep (#126). A press in a reload, in an empty magazine's reload or in a melee's recovery was lost; now it fires and cuts the reload (the magazine keeps what it had; R or an empty magazine reloads again). A held left button no longer delays it 0.16 s, a misreading of her data. Her sounds, tracer and clip start on the press, not about 67 ms later (168 ms over a held left button, 30 fps); the damage is still the server's, up to about 50 ms on. It goes along your crosshair from where your camera was as you pressed, also at a slide's speed: the server works out that point on your own path (a client can't name another); a moving target is where the server has it. One press, one shot: holding the button does nothing more (a question for the owner: her data may say it refires). Played by harness keys and, later, real mouse events; not by a person's hands.
- The first shot of Sojourn's that a client draws no longer hitches, hers or an ally's or enemy's seen by another hero: 362 + 568 ms of frames became 41-68 ms as her, 209 ms became under 45 as a Kiriko watching. Her effect textures are made ahead by a worker as she's picked or first seen (ready about 2 s on: a shot sooner still hitches, for what isn't ready). Her first rounds, reload and Overclock gain the same. Other heroes' first uses have the same hitch, not touched (Kiriko's first ofuda about 250-300 ms) (#126).
- The Charged Shot no longer snaps a melee or Disruptor's clip away; it takes the mouse's movement of that frame (a flick's click 3 of 6 -> 12 of 12); a press in its last 0.15 s fires, measured as the data has it, and its recovery is 0.65 s from a press, not 0.60; at a ping (a dev delay's 100 ms, not real latency) no ghost reload, no ghost or doubled shot in the cases found. One Sojourn's shot no longer silences another's reload (#126).
- A keyboard key's repeat no longer refires it. Mashing near the end of its recovery keeps the instant look. A hacked Sojourn's Q no longer delays her shot's look (#126).
- Mashing the Charged Shot no longer loses presses: a shot every 0.65 s at 10-20 clicks a second, real mouse events (it was 1 to 6 in 5 s). Holding Q shows no shot that its cast would drop (#126).

## 2026-11-05

### On fix/polish-4 (not released, version not bumped; built on fix/polish-3)
- Protection Suzu and Life Grip now wake the slept, end stuns and Hack, and clear what the data and wiki list; knock-downs stay, and the phase keeps those states off (#119). The list is in `Combat.cleanse`.
- Rally: the bashed target is no longer hit again by its shockwave: 70 damage, not 140 (#120).
- Hits pass through the phased: Catnapper's landing and tether, Soundwave, EMP, Hyper Strike, the dart, the bash, the whip, the shockwave. A stun on a knock-down stays a knock-down. No hold is let go while another holds.
- The shockwave no longer goes through walls and barriers (#122). `/kill` and the void kill the phased. Filed, not fixed: #123, #124.
- Kiriko's Suzu line now plays only 0.5 s after an actual cleanse, as the game's data has it, not on every throw (#121). A Suzu at a healthy ally says nothing; poison and fire, which the data doesn't know about, don't count.
- Whip Shot pushes about 8 m on flat ground, as the wiki has it: the game data's 25 m/s and 3 up, one push (8.04 m on a hero; a mob 7.99 m; in Minecraft mode 4.66 m). Shield Bash and Rally's wave use the data's 6 and 3, a much smaller push than before (2.5 m on a hero, was 7.9 m).
- Lucio off a wall ride, and Brigitte off a Shield Bash, land unhurt (#35). Shots you fire at someone phased no longer vanish on your screen. EMP and hack catch a deployable whose owner is phased. Rally's wave reaches someone whose feet are in sight. Whiplash slams into walls, not stairs, slabs or a wall it's brushing, and now slams a Minecraft-mode target too.
- Rally: Brigitte herself takes no overhealth, as Blizzard's April 2023 patch has it (#125). G in the air ends an ability's soft landing; so does staying in water or climbing a ladder, but not what it started on, brushes past or slides down.
- A hero slept or stunned in the air lands as they would awake. A Shield Bash lands her unhurt however it ended, off a ledge too. Whiplash ends with her (G, death, leaving). Guardian Angel, Life Grip, Shield Bash and Power Slide work from water and ladders (#127). Lifeweaver's Space there swims or climbs, and spends nothing, and on a mount it's the mount's. A hero picked mid-fall lands as Steve would, as with G. Riding, lava and cobwebs end a landing. A fall begun in Minecraft mode stays Minecraft's if G comes before the ground.
- Record: techniques/testing/polish4.md.

### On fix/polish-3 (not released, version not bumped)
- Blizzard's Nov 3 patch (#116): Brigitte's Inspire (1 s, 15), Ana's grenade damage 60, Jetpack Cat's health 200, fuel and boost, Sombra's Hotfix 10 s and Weaken 40%.
- Protection Suzu and Life Grip clear Biotic Grenade's anti-heal (#117). Other players see Lucio's wall ride (#115). Hyper Strike's float reaches a struck player; every other push already did (#109). Sigma's Hyper Strike count and Soundwave Rider's charge at the crosshair (#85).
- **HeroInputPayload's shape changed** (a ride's side and yaw): a client and server on builds either side of this don't work together: update both.
- Record: techniques/testing/polish3.md.

### Build 0.3.31 (on fix/polish-2, not released): needs its asset pack rebuilt
- Healing reduction (#103), a player arriving learns what's going on (#96), Juno's lock cancels and Life Grip's prompt (#112), Brigitte's first-person chain (#113), Lúcio's dreads, lean and camera roll (#105), Lúcio's and Mercy's glows (#114).
- The pack: `effects`, `glows`, then `zip` (techniques/building/building.md). An older pack shows in red in the pause menu.

### Jetpack Cat's Lifeline: a real rope (#89; not in a build yet)
- Whoever she tows now hangs under her and trails behind her as she flies, swings past her when she stops, swings wide in a turn, comes up off the ground on a stretch of rope, and rides over a wall.
  They used to copy her speed, keeping whatever offset they had, and stood still at whatever angle they stopped.
- A towed player keeps their keys: their own client pulls them. Not yet played with a real second player.
- Her view backs off to 6.75 m with someone on the rope, as her data has it (3.5 m seeking), so you can see them.
- Mobs lean along the rope; heroes with a towed pose play it.
- The rope flies out from her arm and back. It breaks if it's pulled through terrain from any direction. Jump to Detach keeps what you had across.

## 2026-11-02

### Brigitte's Barrier Shield fixed (#88; not in a build yet)
- With the shield up she no longer turns round and round: her shield-up stand is held still, as every turn-in-place
  stand now is (found by what the clip does, not by name: Sombra's stealthed stand and Mercy's blaster stand too).
- Raising the shield moves the view behind her, as Overwatch does (her data: 2 m back, 4 m in Rally, a 0.3 s blend, first
  person for the start of a Shield Bash), with the crosshair on what she aims at.
- The barrier now stops a blast whole: a creeper or TNT that breaks it no longer hurts or throws her, a creeper right
  against it is blocked, and a blast is charged to it once. Her armor no longer shrinks hits on the barrier.
- Dying with the shield up no longer brings her back holding it; a player who comes into range sees it already up.

### Build 0.3.30 (Sojourn, the tenth hero)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.30): Sojourn's models (`tools/clipmaps/sojourn*.txt`: her body, first-person
arms and Railgun with its emote clips), her emote clips (`sojourn_clips.txt` into `sojourn_clips.glb`), her emote props (`props
<extraction> sojourn`), her effects' masks (`effects`), her sounds, voice, emote sounds and voice lines (`sounds`), then `zip`.
- **Sojourn, the tenth hero and the first Damage hero** (#2), Sharpshooter, from her game data and the public numbers
  (`SojournStats`, each number with its source): 225 health.
  - **Railgun** (left button): 16 rounds a second, 9 damage (x2 to the head), no falloff, 45 rounds; each hit builds
    **energy** (+5, +10 on a crit) shown under her crosshair.
  - **Charged Shot** (right button): spends all the energy, 20 + energy damage (x1.5 to the head), through every enemy in
    a line, stopped by blocks.
  - **Power Slide** (Shift): a fast low slide, jump out of it for a long, high leap; no fall damage when it lands her.
  - **Disruptor Shot** (E): a field that deals about 90 a second through armor for 3.5 s.
  - **Overclock** (Q): her energy fills fast for 8 s.
  - **Sharpshooter:** crits take time off Power Slide's cooldown. **Perks:** Overcharged, Deceleration Field, Dual
    Thrusters, Friction Generators.
  - Her animations, effects, sounds and voice from her data; her 11 emotes with her Railgun and mic as the data places
    them; her voice lines on the communication wheel.
- The select screen gains its first group headers beyond Support (Damage); a group is never narrower than its header.

### Build 0.3.29 (fixes)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.29): the additive animation clips re-exported with
`tools/owm_survey.py`'s fixed additive test, or patched in place with `tools/neutralize_additive.py` (Lúcio's wall-ride
and reload leans, Jetpack Cat's melee, Juno's 1P fidget) and the renamed pose clips (`tools/rename_glb_clips.py`:
Brigitte's, Sombra's 1P); then `sounds` (the new voice lines) and `zip`.
- **Voice lines for Ana, Sombra, Brigitte and Lifeweaver** (#77): their Voice Lines tab lists every unlock (41, 45, 35,
  22), each said from the communication wheel with its exact subtitle (read from the game's own text, quotes included).
- **One convention for every animation layer** (#75): layers add in each bone's own frame, as Overwatch's importer does.
  Some clips had been exported with whole poses where only changes belonged; they're fixed in the export.
- **Minecraft mode, first person: items in each hero's own hand** (#78): the hand that's actually in view holds the
  item, as Kiriko holds hers, and moves with it; an item with no hand on its side is drawn Minecraft's way; the swing
  turns the arm holding it. Right- and left-handed.
- **Juno in water and lava** (#79, #80, #81): Glide Boost keeps its speed in a liquid and always gets its burst; Orbital
  Ray's circle lies on a liquid's surface.
- **Effects over water, behind glass, at low frame rates:** effects at a liquid's surface draw after the water (not
  dimmed); behind stained glass, ice or water they're tinted as before; attached effects (Brigitte's barrier) no longer
  flicker at low frame rates.
- **Improved Transparency (Video Settings) no longer crashes** with a hero picked, and effects and shadows draw right
  in it.
- **Mercy's Valkyrie flew at 22 m/s, not 9,** until her first Guardian Angel launch: fixed.

## 2026-11-01

### Build 0.3.28 (Juno, the ninth hero)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.28): Juno's model (`tools/clipmaps/juno*.txt`: one body for
both views, her gun and torpedo pod as geosets), her emote clips (`juno_clips.txt` into `juno_clips.glb`) and emote props
(`props <extraction> juno`), her effects' masks and meshes (`effects`: the ring, the ray's half shells and disc), her
sounds, voice, emote sounds and Voice Lines (`sounds`), then `zip`.
- **Juno, the ninth hero** (#1), Support, Survivor, from her game data, the public numbers and the owner's Workshop
  recording (`JunoStats`, each number with its source): 75 health and 150 shields.
  - **Martian Mediblaster** (left button): volleys of 12 rounds, 7.5 damage (x1.5 to the head) or 6 healing each, 180
    rounds, 1.5 s reload.
  - **Pulsar Torpedoes** (right button, held to lock, then left to fire): up to 40 m, locks in 0.35-1.0 s by distance;
    85 to each enemy, 85 at once and 50 over 2.5 s to each ally; 10 s cooldown, 2 s if none was locked.
  - **Martian Overboots** (passive): a double jump (10.8 m/s up), and holding jump in the air slows her fall to 3 m/s; no fall damage.
  - **Glide Boost** (Shift): +14 m/s, easing to 7.7 m/s, 4 s of level flight that climbs walls and stairs; 6 s cooldown.
  - **Hyper Ring** (E): a ring thrown ahead; allies crossing it get +50% speed for 3 s.
  - **Orbital Ray** (Q): an 8 m ray landed ahead that walks forward for 8 s, 85 healing a second and +30% damage to allies
    inside.
  - **Perks:** Familiar Vitals, Locked On, Faster Blaster, Lift Off.
  - Her animations, effects, sounds and voice from her data; her emotes with their props and sounds; her Voice Lines on
    the communication wheel.
- **Brigitte's Shield Bash** as recorded in the real game (#76): 25.85 m/s for 0.256 s with gravity, then 15 m/s bleeding
  off.
- **Jetpack Cat's flight** as recorded (#60): its speed-up, slowing and boost curves.
- **A quick click is no longer lost** (every hero): at a low frame rate a click's press and release could reach the server
  between two ticks, and the hero never fired (found in Juno's release play).

### Build 0.3.27 (Brigitte, the eighth hero)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.27): Brigitte's models (`tools/clipmaps/brigitte*.txt`: her
body, first-person arms, flail, flail head and shield; the flail, head and shield with their emote clips through
`owm_survey.py --clips-from=<her Emote folder>`), her emote clips (`--glb --clips-only
--keep=tools/clipmaps/brigitte_clips.txt --emotes=...` into `brigitte_clips.glb`), her emote props (`props
<extraction> brigitte`), her effects' masks and meshes (`effects`), her sounds, voice and emote sounds (`sounds`),
then `zip`.
- **Brigitte, the eighth hero** (#65), Support, from her game data and the public numbers (`BrigitteStats`, each number
  with its source): 175 health and 75 armor (armor takes 7 off each hit, at most half).
  - **Rocket Flail** (left button, and her quick melee): a 6 m sweep, 45 to every enemy in it, forehand and backhand
    in turn; its head flies out on its chain as in Overwatch.
  - **Barrier Shield** (right button, held): a 300 barrier ahead of her (her and allies behind it take nothing from
    the front, blasts included), 30% slower while up, back from 2 s after it's lowered; broken, 5 s down.
  - **Shield Bash** (left button with the shield up): a 0.3 s dash, 70 and a push to the first enemy reached.
  - **Whip Shot** (Shift): the flail head flung 20 m, 70 and a hard push. **Repair Pack** (E): 3 charges, an ally in
    your aim healed 25 at once and 50 a second for 2 s, a charge back every 5 s.
  - **Inspire:** her hits heal her and her allies within 20 m 12 at once and 45 over 4 s.
  - **Rally** (Q): 10 s of +100 armor, 15% speed and a 750 barrier half as wide again; overhealth for allies within
    8 m; her bash stuns for 0.75 s and sends out a shockwave.
  - **Perks:** Combat Medic, Morale Boost, Inspiring Strike, Whiplash.
- **Her sounds and voice** (`tools/soundmaps/brigitte.txt`, 111 events), **her effects from her data**
  (`tools/reference/brigitte-effects.md`: the swing arc, the barrier's field, the bash's jets, Rally's dome and more),
  **her 16 emotes from the data** with their props (Mic Drop's mic, Katt the cat, Recalibrate's tool) and the flail,
  head and shield playing their own emote clips.
- **Fixed:** a stunned player (Rally's bash) could walk; now they're held still for the stun and let go after it. Any
  hero's emote data could carry a second weapon's put-away windows only for Mercy; any key now.

### Build 0.3.26 (Sombra, the seventh hero)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.26): Sombra's emote clips (`owm_survey.py --glb --clips-only
--keep=tools/clipmaps/sombra_clips.txt --emotes=...` into `sombra_clips.glb`), her emote props (`props <extraction>
sombra`: the holograms and her tablet now export as light), her effects' masks and meshes (`effects`), her sounds,
voice and emote sounds (`sounds`), then `zip`. `build_asset_pack.py` takes `OC_ASSET_PACK` to build into another
worktree's pack.
- **Sombra, the seventh hero** (#64), the Support since Blizzard's 2026-10-06 rework, from her game data and the public
  numbers (`SombraStats`, each number with its source):
  - **Machine Pistol** (left button): hitscan, 20 shots a second, 60 to a clip, falloff from 20 m, head hits x2.
  - **Hotfix** (right button, held): after a 0.5 s channel, an ally in your crosshair is healed 65 at once and 25 a
    second up to 175; 2 charges. Aimed at an enemy Lifeweaver's platform or tree, it hacks it for 10 s (no charge).
  - **Cyberspace** (Shift): a projectile opening a 5 m zone for 3 s: enemies inside take damage and deal 50% less,
    allies are healed.
  - **Translocator** (E): a beacon that teleports her by itself on touching terrain or 12.25 m out, then 6.5 s of
    stealth (+60% speed; enemies within 4 m see her; mobs lose her).
  - **EMP** (Q): 20% of current health to every enemy within 15 m in sight, and hacks them: their abilities locked 3 s
    (a mob's special moves stop: arrows, fuses, fireballs), revealed 8 s.
  - **Conspirator:** an icon over each enemy player whose ultimate is ready. **Perks:** Life Hack, CTRL ALT ESC, Data
    Packet, Cybersecurity.
- **Her sounds and voice from her Wwise events** (`tools/soundmaps/sombra.txt`, 108 events), **her effects from her
  data** (`tools/reference/sombra-effects.md`), **her 20 emotes from the data** with their props (umbrella, mic,
  puppet, pet robot, presents, her hologram tablet and screens).
- **Changing heroes with no bed:** Minecraft spawns you anywhere within its spawn radius (10 blocks) of the world spawn,
  on joining or after a death, and the hero menu said "go back to your bed" where you stood. That whole area (and 5
  blocks round it) is the spawn room now; where you last respawned counts too.
- **Emote props' own sounds** now play: Sombra's Pet Slicer pet, Kiriko's Fox Cuddles fox and Whirlwind were silent.
- **Kiriko's, Lúcio's, Mercy's and Jetpack Cat's emotes** follow two rules Ana's brought: Listen Up and Salty put
  Lúcio's amplifier and Mercy's staff away for the whole emote, and gallery-preview clips are left out.
- **The ready ultimate's icon** showed a blank disc for Ana, Lifeweaver and Sombra (Kiriko's fox was the fallback).
- Found playing her and fixed: the first Translocator was the Community Crafted mode's (E again to teleport, a 15 s
  beacon); a teleport straight up hurt her on landing; Regifted played her tablet's clip and stood still; the emote
  holograms were solid grey; effect palettes drew whole squares.

## 2026-10-31

### Build 0.3.25 (Ana; Life Grip's bud; Mercy's, Lúcio's and Lifeweaver's 0.3.24 fixes)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.25): Ana's models and emote clips (`owm_survey.py --glb
--keep=tools/clipmaps/ana[_1p|_rifle|_pistol].txt`, her emotes with `--clips-only --emotes=...` into `ana_clips.glb`), her
emote props (`props <extraction> ana`), her icons (`ui`), her effects' masks and meshes (`effects` with
`research\ana\fx` first), her sounds, voice and emote sounds (`sounds`), then `zip`.
- **Ana, the sixth hero** (#63), from her game data and the public numbers (`AnaStats`, each number with its source):
  - **Biotic Rifle** (left button): a dart that heals a hurt ally or hurts an enemy 75 over 0.5 s, passing through allies
    at full health; 15 to a clip, 1.5 s reload. **Take Aim** (right button): zoomed, 65% slower, the shot hitscan.
  - **Sleep Dart** (Shift): sleeps what it hits for 5 s; damage after the first 0.5 s wakes it. 14 s cooldown.
  - **Biotic Grenade** (E): 90 healing to allies (Ana too) and 90 damage to enemies within 4 m; allies' healing +50% and
    enemies can't be healed for 3 s. 12 s cooldown.
  - **Nano Boost** (Q): the ally in your crosshair (else yourself) healed 250, dealing 50% more and taking 50% less for
    8 s. Each hero says their own boosted line.
  - **Perks:** Local Anesthetic, Speed Serum, Biotic Bounce, Headhunter.
- **Her sounds and voice, from her Wwise events** (`tools/soundmaps/ana.txt`, 101 events): every moment of her kit, her
  own in her head, the target's in theirs (healed, hit, slept, boosted), everyone else's at it.
- **Her effects, from her data** (`tools/reference/ana-effects.md`): muzzle flash, the darts' and grenade's trails, the
  scoped tracer, heal and harm hits, block marks, the sleeper's Zs, the grenade's burst and splat, the boost's and
  anti-heal's pluses, Nano Boost's beam and glow, Local Anesthetic's dome and numbed enemies.
- **Her 16 emotes, from the data**, with their props and sounds: the rifle put away where each emote says (Listen Up and
  Salty for their whole length, from the shared emote tree's data), Tea Time's cup and teabag, Protector's saucer,
  Candy's bucket, the beach ball, the dropped mic, Yut Nori's four sticks.
- Found playing her and fixed: darts hit the ground again every tick (one Sleep Dart: 134 hits); the muzzle flash filled
  her own view; the heal flash and boosted glow sat inside the target; Tea Time's teabag, Mic Drop's mic and Listen
  Up's rifle floated off her hands (the owner: "the gun just kinda floating"); Heroic played her gallery idle instead.
- **Life Grip's bud** at its real size round the whole ally (#74; the owner: "too small and centers on the feet").
- **Mercy:** a Jump or Crouch pressed with Guardian Angel's Shift launches once she's flying (#57).
- **Lúcio** stops on the ground in about half a second on either song, as the owner's Workshop recording (#57).
- **Lifeweaver's Petal Platform** opens at the foot of a wall or a step; his first-person hand holds still.
- Workshop: one movement recorder for every hero, with CSV and SQLite output.
- Not yet: Kiriko's, Lúcio's, Mercy's and Jetpack Cat's emote data predate the gallery-preview and Listen Up / Salty
  rules (regenerating it applies them).

## 2026-10-29

### Build 0.3.23 (Hello waves; Lifeweaver's back petals)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.23):
- Lifeweaver's model again, with the fixed exporter.
- Each hero's wave clips, exported with `owm_survey.py --glb --clips-only --keep=tools/clipmaps/<hero>_clips.txt` and
  `<hero>_1p_clips.txt` into `hero_models/<hero>_clips.glb` and `<hero>_1p_clips.glb`.
- Then `zip`.

- **Hello waves, from the game data** (the owner: "hello animations aren't in the game. They should be"):
  - the communication wheel's Hello plays each hero's own gesture, in third and first person, and its voice line 0.3 s
    later, as the game does;
  - Lúcio waves, Mercy waves with her staff or her blaster out, Kiriko brings two fingers to her brow, Jetpack Cat
    lifts a paw, Lifeweaver puts his palms together and raises them;
  - firing cuts it short.
  - The game plays it through the callout's own graph under a numbered animation id that earlier passes had filed as
    "meaning unknown".
- **Lifeweaver's back petals in their own pink** (the owner: "LW's petals on his back aren't pink correctly"). They were
  plain white: the exporter took the engine's blank texture as their colour instead of their own art.
- New clips no longer need a whole model re-exported: a hero's extra clips go in a small file of their own, merged into
  the model by bone name.
- Not reproduced, from 0.3.22: Jetpack Cat's Purr sphere tints the whole view for about a second when you're inside it.
  Left as it is.

### Build 0.3.22 (Lifeweaver)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.22): his models (`owm_survey.py --glb --entity=...
--keep=tools/clipmaps/lifeweaver[_1p|_platform|_tree].txt` into `hero_models/`, the seed 126CC as `lifeweaver_seed` and
`projectile_lifeweaver_seed`), his icons (`ui`), his effects' masks and meshes (`effects`), his sounds and voice
(`sounds`), then `zip`.
- **Lifeweaver, the fifth hero** (#39), from his game data and the public numbers (`LifeweaverStats`, each number with
  its source):
  - **Shields, the mod's first:** his top 50 of 250 are shields. Damage takes them first; healing fills his health,
    then them; and they come back by themselves 3 s after the last hit at 30 a second. Blue pips after his health; "200 health, 50 shields" on the
    select screen.
  - **Healing Blossom** (left button): hold to charge (1.15 s, and slowly by itself even put away), let go to send it to
    the ally you aim at; 10 to 90 health by the charge. It homes in and passes through walls. His flower blooms in his
    hand as it charges, from his data. A ring marks the ally while you charge.
  - **Thorn Volley** (right button): 11 volleys a second of two thorns, 6 each. The right button swaps to it, the left
    back; 1 / 2 and the scroll wheel too. A reload refills both; the one put away refills in 2 s.
  - **Petal Platform** (Shift): a lift. Step on it and it rises 9 m in under a second, carrying whoever is on it; 12 s up
    in all, down again after 2 s with no one on it; a jump off it while it rises goes higher. Its time up shows on the
    Shift box. Shift again takes it away. Stepping off the top doesn't hurt.
  - **Rejuvenating Dash** (Jump in the air): about 8 m along your keys, healing 55.
  - **Life Grip** (E): pulls an ally (a player, a pet, a villager) to just in front of you, healed 75, cleansed and
    protected on the way; their Jump lets go.
  - **Tree of Life** (Q, then the left button where the ring shows; the right cancels): heals allies around it 150 as it
    sprouts and 90 every 1.75 s, half the overheal as overhealth (up to 100). Q again fells it.
  - **Perks:** Petal Protection, Dashing Escape, Superbloom, Sow the Seed (quick melee with the Blossom out).
- **His sounds and voice, from his effects' Wwise events** (`tools/soundmaps/lifeweaver.txt`):
  - Every moment of his kit: the blossom's charge hum (higher and softer the less it charged), its throw and heal; the
    thorns' firing and hits; the platform's throw, landing, armed hum, rise, raised hum, last-5-seconds ticking,
    descent and breaking; the dash; Life Grip's cast, vine and landing (the gripped ally hears their own); the tree's
    aim, sprout, hum, eight pulses, healing, withering and end; Superbloom and Sow the Seed.
  - His own in his head, everyone else's from him or the prop, each as far as the game's copy reaches.
  - His voice lines for his abilities and the shared moments, and the Tree of Life's line (allies' and enemies').
- **His effects, from his data** (`tools/reference/lifeweaver-effects.md`): the blossom's gold flight and heal burst,
  the thorns' streaks and hits, Superbloom's flash, the platform's egg trail, bloom, armed swirl, rise trails, raised
  glows and breaking into petals, the dash's sash ribbons, Life Grip's vine, bud and flower, and the tree's aim rings,
  sprout, pulses and glow. Found playing and fixed: the blossom and thorns flew as blocky item sprites; the platform's
  bloom and Superbloom drew grainy squares; the platform broke into a white cloud; its rise trails were rectangles;
  inside the tree's wave the view went white-gold.
- Found checking his sounds: healing never reached his shields (the wiki's Hit points page says shields take healing,
  health first); the dash healed 66 instead of 55 (one tick too many); a Superbloom kill played his melee-kill line.
  All fixed and checked in game: 50 damage then a dash, 16 -> 20; 100 damage then a dash, 12 -> 16.4.
- Found playing him (two clients, a night fight, the select screen, rejoining, deaths, G and H): the select screen drew
  him too big; first person filled with his own body when firing (additive clips used as poses); the platform rose
  without its rider, then fought its rider's client, then let riders slide off; stepping off the raised platform hurt
  (75 in survival); the dash carried him 12 m; a gripped player's Jump answered 0.4 s late; a platform thrown at a wall
  bounced 18.7 m back; firing threw his third-person model back with a leg kicked out. All fixed and played again.
- Not yet: Minecraft mode's held item sits at his fingertips; the platform's walkable size and the tree's canopy
  collision are ours (the owner's call, lifeweaver-plan.md "Open").
- Played before the merge (two clients, survival and creative, day and night): every ability and perk with its
  effects and sounds, from both players' side and from another team; a night fight with zombies and skeletons (he
  died twice and came back as Lifeweaver with his ult charge); G to Minecraft mode, a block broken by hand, G back;
  Save and Leave, rejoin: hero, ult charge and perks kept, his platform gone. Not reproduced: in the first fight's
  first volley no thorns left his hand; five tries at the same moment (straight down, the crosshair on a zombie,
  being hit, the swap from the blossom, at night) all fired.

### Build 0.3.21 (Jetpack Cat's own assets; Lúcio's song indicator and Sound Barrier)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.21): two new masks for Jetpack Cat's shot trails (`effects`)
and Lúcio's song icons, cut from his ability icons (`ui`), then `zip`.
- **Jetpack Cat on her own assets** (#59):
  - Her shot trails use the masks her data pairs.
  - Each volley's centre shot shows two tori at her paw. It had never looked like a centre shot on any client: the
    server didn't tell clients which shot it was (found playing).
  - Purr: her spheres flash, her tori pulse flat, and its gold range wall (9.8 m out) is new.
  - Lifeline's hook: a cone held under it, bubbles rising, and arcs round the one she tows.
- **Lúcio's song under the crosshair** (#61), as the owner's screenshots show it:
  - The song playing lights up 200 px out with a wave running in; the other sits dim closer in.
  - Amp It Up adds a dashed arc.
  - The plus and chevrons are his own (cut from his ability icons); the rest is drawn, measured from the screenshots.
- **Sound Barrier, as the Workshop recording measured it:** a 1.07 m hop (it was 1.6 m), then Blizzard's 240%
  gravity from the cast's end until he lands.

## 2026-10-28

### Build 0.3.20 (Jetpack Cat's Lifeline; Lúcio's wall ride, measured)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.20): Jetpack Cat's effect meshes (her rings and her arm's
cone) and masks are new (`effects`, then `zip`).
- **Jetpack Cat's Lifeline, as her graph runs it** (#55): Shift switches it on and it seeks. A paw marker on the ground
  under her, rings opening on it and a glow at her arm's tip (her own assets, #59 in part). Allied mobs are caught by
  themselves; a player takes it with Interact (an "F LIFELINE" prompt). +30% speed while on, a 2 s cooldown, and the
  rope runs from her arm to just over the ally's head. A player who joins, respawns or comes into range sees it too
  (found playing with two players).
- **Third person for her abilities shows what she aims at:** Minecraft's camera sits on her line of sight, so
  Catnapper's marker was always behind her head. While Lifeline or Catnapper holds the view, it rises 1 m and looks at
  the point she aims at. Catnapper's aim (rings, ground glows, lines from her paws) comes from her data, and
  cancelling takes it away at once. Her landing's smoke drew as white squares; it's soft now.
- **Lúcio's wall ride, as the owner's Workshop recording measured it** (151 rides, `tools/reference/lucio-wallride-log.md`;
  #57):
  - He rises fast and levels off about 2.7 m up, wherever he looks.
  - He keeps the way he got on: look anywhere, and jump off and back on to turn.
  - Extra speed from a chain of wall jumps holds 0.3 s, then brakes to the wall speed.
  - The leap peaks 1.41 m up.
  - He gets on from about 1 m away (more forgiving).
  - Crouching off or riding off the end keeps his upward speed.
  - Corners at full speed, and 1-block steps from any jump timing.
- **Workshop recorders:** the instructions say where the log file goes (both Workshop Inspector settings; a Documents
  folder synced by OneDrive), and the leave event's jump reads "jump on leaving" (it read as a stuck "jump held").
- New issues: #61 (Lúcio's song indicator under the crosshair) and the next heroes, one each (Lifeweaver #39, Ana
  #63, Sombra #64, Brigitte #65, Juno #1, Sojourn #2, Sigma #68, D.Va #69, Pharah #70, Tracer #71, Cassidy #72,
  Junkrat #73).

### Build 0.3.19 (the owner's 0.3.18 playtest)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.19): 0.3.17 and 0.3.18 shipped Jetpack Cat's old models and
none of her data pass's sounds (#50: the pack was assembled from two worktrees and the older files won). Fixed in
the pack: her fur-coloured models, her emote sounds, paw hit sounds and voice lines (every hero's sounds rebuilt).
- **Jetpack Cat** is visible again, in first and third person and on the select screen (#50); her HUD portrait sits in
  its frame (#54: every hero's HUD head now uses the art's own frame); third person while towing with Lifeline and
  through Catnapper (#55, part: switching Lifeline on with nobody attached comes with its rework).
- **Every hero:** running jumps onto 1-block ledges don't need timing (#56): a hero who met a ledge on the way down
  hung at its edge; now she's carried over it, from 0.6 m below its top.
- **Mercy:** the damage boost beam is blue (#51); a resurrected villager gives the discounts of a cure (#52); Guardian
  Angel's launches are more forgiving (#57: 0.6 s after arriving, full momentum after 0.6 s of flight).
- **Lúcio:** Sound Barrier's overhealth shows in the hero HUD, in the number and as green pips (#53).
- **Mic Drop:** the released mic falls, bounces and tumbles (#58).
- Workshop recorders for Lúcio's wall ride and Jetpack Cat's flight (#60), each with its instructions
  (`tools/workshop/`).

### Build 0.3.18 (Mercy, a second pass over her data)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.18): her staff's model now carries its three emote clips
(`tools/clipmaps/mercy_staff.txt`), then `zip`.
- **Guardian Angel's launch carries:** for 1 s after a launch nothing slows her in the air (0.5 s in Valkyrie, where
  her speed cap is 22 m/s and knockback a fifth), as her data does. Valkyrie's crouch launch rises at 26.5 m/s for
  0.5 s (13.3 m up); the Crouch press itself no longer brakes it.
- **Guardian Angel's target marker:** the cyan brackets Kiriko's Swift Step shows (the same marker in the game's
  data), on the ally Shift would take her to, while it's ready.
- **The hero select:** Mercy holds her staff; Lúcio's amplifier is in his hand in his hold (put away in his intro), as
  the select screens' own data says.
- **Her staff animates in Caduceus, Parasol and Flurry** (each emote's data plays a clip on it).
- `tools/emote_data.py` reads the emotes' weapon controls raw (TankLib misreads them): Lúcio's data regenerated
  identical, Mercy's per weapon.
- Not yet: the high-momentum launch's extra sound (B26F: found, its loudness not decoded), the staff's own select-screen
  animation (not extracted).

### Build 0.3.17 (Mercy; Jetpack Cat's body and her data pass)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.17): Jetpack Cat's models re-exported (her fur's colour, see
below), Mercy's models (body, first person, staff, blaster, her emote props), `ui`, `effects` (her masks) and
`sounds`, then `zip`.
- **Mercy, the fourth hero:** pick her on the select screen (or H at your bed). Her kit was read from her game data
  graph by graph (`E:\Overwatch Archive\research\mercy\kit_details.md`), the numbers from the latest patch notes.
  - Caduceus Staff: left button heals (55/s), right boosts damage (+25%), locked on within 15 m; it holds 1.0 s out of
    sight (her data; the wiki says 1.3). Caduceus Blaster on 2 / the scroll wheel: 20 a round, 5 a second, 25 rounds,
    reload 1.4 s (the ammo is back at 0.91 s); the rounds leave her blaster's muzzle.
  - Guardian Angel (Shift): flies to the ally nearest the crosshair (or her beam's target first) at 17 m/s and stops
    beside them, 3.7 m short, as her data does; Jump launches the way you look, Crouch straight up (20.4 m/s with a
    full second of flight), back + Jump away and slower; Jump or Crouch still work for 0.35 s after arriving. Not
    toward an ally within 4 m.
  - Angelic Descent (hold Space or Crouch in the air), Resurrect (E, 5 m, 1.75 s), Flash Heal (R, on the ally your
    beam holds), Valkyrie (Q: 15 s of flight at 9 m/s, chained beams, unlimited blaster ammo, 25 m/s Guardian Angel,
    a 26.5 m/s super jump). Her perks, HUD, effects, sounds, voice lines and 20 emotes (with their props and sounds;
    her staff and blaster put away or kept per emote, as each clip's data says).
  - An ability's landing (a Guardian Angel launch, Valkyrie ending high up) never hurts her: it did (half her health,
    or death from Valkyrie's end), found playing.
  - Not yet (open, in `tools/reference/mercy-plan.md`): the staff's own animations in Caduceus, Parasol and Flurry;
    Guardian Angel's target preview; a few values the data doesn't hold (which way her targeting cones are measured,
    Valkyrie's vertical speed). Valkyrie drifts when you let go, per her data's air drag: tell me if it feels wrong.
- **Jetpack Cat:**
  - **Her cat is drawn.** 0.3.16 showed an empty jetpack with eyes and a tongue: her fur's colour texture wasn't
    linked by the model exporter, so the whole cat came out colourless and invisible. (Thanks for spotting it.)
  - Her emotes (Heroic, Salty, Listen Up, Mic Drop: props and sounds), her voice lines, the jetpack's idle flames and
    Frenetic Flight's trails on her own nozzles, the volley's flare at her paw, her shots' hit sounds, the data's hit
    sizes, Lifeline's rope snapping at 3 rope lengths, her select-screen showcase, her first-person rise and sink.

### Build 0.3.16 (Jetpack Cat; every hero's damage, knockback and rejoin fixes)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.16): her models (`owm_survey.py --glb --keep=tools/clipmaps/
jetpack_cat.txt` and `_1p`, with her Gameplay3P / Gameplay1P entities), `ui`, `effects <extraction>
"E:\Overwatch Archive\research\jetpack_cat\fx"` (her masks are in her research folder) and `sounds`, then `zip`.
- **Jetpack Cat (#38), the third hero:** pick her on the select screen (or H at your bed).
  - She always flies: W where you aim, Space up, Crouch down, 5.5 m/s from her data's flight mover; Frenetic Flight on
    the right button (17.8 m/s, an energy bar on its box: 40/s burnt, 25/s back after 0.75 s).
  - Biotic Pawjectiles on the left button: 4 paws and a centre shot a volley, healing allies and hurting enemies (24 a
    body volley, 40 to the head). Lifeline (Shift) tows an ally on a 4 m rope, healing 25/s; a towed player jumps off
    after 0.6 s; allies let go land unhurt. Purr (E): 30 damage and a push, then 4 pulses of healing waves (300).
    Catnapper (Q): aim (a target ring), dive, knock down, carry the nearest enemy away for up to 4 s.
  - Her four perks, her HUD, her flight animations and action layers, her effects and sounds read from the game data
    (`tools/reference/jetpack_cat-effects.md`, `tools/soundmaps/jetpack_cat.txt`), her voice lines.
  - Not yet: her emotes, the jetpack's idle flames, her enemy-hit and wall-hit sounds (not extracted). In Minecraft
    mode's first person she shows Minecraft's arm and item (her paws are on her controls: how she should hold an item is
    the owner's call).
- **Fixed for every hero** (found playing her):
  - Damage after the first hit in half a second was dropped (26.x moved the hurt cooldown to `damageCooldownTime`):
    **Lúcio's volleys did a quarter of their damage** (22 instead of 88); now all four rounds land.
  - A mob's hit could throw an airborne hero down at 22 m/s (knockback from a stale server speed).
  - Joining a world saved on the death screen lost the hero select (no hero after the respawn); it opens again.
  - The game froze if an action's held clip was one frame long (her first-person Catnapper aim).
- **Played** (dev client; the harness's keys and mouse path, as the game window sat behind another app): the commits
  on `feature/jetpack-cat` list every measurement. With a second player (LAN): towed 30 m up and let go (landed 20/20),
  jumped off the rope (launched), saw her fly and shoot. In the Nether, a boat, water, at night against zombies and
  skeletons (a scripted fight: it lost, its aim lags moving mobs).
- **General play before main** (fresh client from `next`, new survival world gp0316 with real terrain, a real night):
  Kiriko from the select screen on join healed a hurt villager 10 -> 19.6; Lúcio from the hero menu (H at the spawn
  point) healed it 12.3 -> 18.1 with his song and did 6.7 a volley to a zombie (four rounds); Jetpack Cat from the hero
  menu flew, shot and Purred the villager to full; /kill and respawn as her; save and leave, rejoin (the select screen,
  Enter keeps her); Minecraft mode: planks crafted by mouse in the inventory, a chest placed and opened, the planks
  kept in it (read back: 4 oak planks); drowned in Minecraft mode and respawned as her; G back to hero mode and flight.
  Not done by hand: breaking a block (holding attack needs the window focused).

### Build 0.3.15 (Lúcio's movement reworked; his wall-ride sounds under the music)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.15): the sounds (`build_asset_pack.py sounds`) and Lúcio's props
(`props <source> lucio`), then `zip`.
- **Lúcio's movement, reworked after the owner's playtest** ("cancer to play": space glued him to every wall, jumping up
  a block was nearly impossible, W/S didn't steer, corners didn't work). From the game data and a research pass on
  reimplementations and measurements (`tools/reference/lucio-movement-research.md`):
  - His own skating mover from the data: a 0.6 s glide to a stop, and air speed kept up to twice his run speed. He had
    every hero's: stopping dead, and a wall jump's speed gone at once.
  - He only rides a wall that covers him from waist to head: jumping up a block with space held lands on it.
  - W rides the way the camera faces along the wall, S the other way, neither keeps going; turning the camera turns
    him round. He rises slowly, more looking up (ours: no source measures it).
  - Corners: inside corners turn him onto the next wall, outside corners and pillars wrap him round; a wall that just
    ends lets him fly on, and letting go within 0.2 s still jumps.
  - The leap off works (it fell straight down before), as his wall-ride graph has it: a jump 1.15 times his own (6.58
    m/s up) plus 2.5 m/s along where he looks with W held (the wiki's 6.54 / 9.12 / 4.12 up looking ahead / up / down). Speed on a wall eases to wall speed (7.15 m/s; 8.53 with Speed Boost)
    from above and below, so brief touches keep a chain's speed. 0.5 s between rides, 2 m before the same wall.
  - Played on a course (a step, a long wall, an L, a pillar, parallel walls): numbers in the commits.
- **His wall-ride sounds were the loudest thing in the game** (the owner): 9 dB over his music. Now 8 dB under it.
- Dance Party's amplifier is placed on the DJ booth as the data says (inside its centre).
- **General play before main** (fresh client from `next`, new survival world gp0315): Kiriko from the select screen
  on join killed a summoned zombie at night (Monster Hunter) and healed a hurt villager 8 -> 17.6; /kill and respawn;
  Lúcio from the hero menu at a bed healed it 10.6 -> 18.3 and rode the arena wall (7.15 m/s, rising) and leapt off
  it; save and leave, rejoin (the select screen); Kiriko died to a skeleton in the night and respawned; Minecraft mode:
  a log broken by hand, planks crafted by mouse, kept in a chest; G back to hero mode. The data's wall jump came after
  this play and was played on its own (commit 8b1dcc1). Not tried: a second player, the Nether, boats, water.

### Build 0.3.14 (emote sounds; Lúcio's emotes, effects and voice lines; his reload with Amp It Up and Crossfade)
0.3.13 was a check-in build handed to the owner earlier the same day (emote sounds, Lúcio's emotes and reload, without
his effects and voice lines); 0.3.14 is the release.
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.14): Lúcio's model with his 17 emotes
(`owm_survey.py --glb --keep=tools/clipmaps/lucio.txt --emotes=...`), his emote props (`build_asset_pack.py props
<source> lucio`), the emote sounds and lines and his voice lines (`build_asset_pack.py sounds`,
`tools/soundmaps/emotes.txt`), his effect masks (`build_asset_pack.py effects <source>/Effects`), then `zip`. A
check-in build of the first part went to the owner earlier the same day.
- **Emote sounds and lines (#48, the owner: Killer Beam):** each emote clip's sounds and voice lines play when the
  clip reaches them, as the game data times them (Killer Beam: "Killer Beam! ...or whatever" 2.53 s in, then its
  whooshes and a cloth rustle). Kiriko's 23 emotes (63 sounds, 15 lines) and Lúcio's 17 (54 sounds, 5 lines), each
  built from its Wwise events: dance music restarts with its loop, some sounds play only some times, some only the
  emoting player hears. Nobody has compared them with the game by ear yet.
- **Lúcio's 17 emotes** on the communication wheel, with their props (the DJ booth, the gift, the ball, the bat, the
  mic, his instrument). His Sonic Amplifier stays in his hand (Heroic, Listen Up, Salty) or is put away, as each
  emote's data says. Not yet: the amp that sits on the DJ booth.
- **Lúcio's reload (follows #47), from the game data:** Amp It Up and Sound Barrier end a reload (the ammo stays
  unless it was back already); Crossfade doesn't, and no longer replaces the reload's animation. An empty clip reloads
  by itself after a melee, Amp It Up or the barrier.
- **Lúcio's ability effects**, from the game data (`tools/reference/lucio-effects.md`): his rounds (a yellow-green
  glow shedding rings, hits on targets and blocks), Soundwave's rings flying out, his song on his skates (amber trails
  for Healing Boost, green-cyan for Speed Boost, a column on a swap), Amp It Up's rings and sparkles, the wall ride's
  sparks, Sound Barrier's ground ring, its slam and the shield's look on each ally, white speed lines on allies under
  amped Speed Boost. Not drawn: the shield's skin shimmer.
- **Lúcio's 44 voice lines** on the communication wheel's voice page.
- His song now ends when he dies (his skates glowed on as he lay dead).
- **General play before main** (fresh client from `next`, new survival world gp0313, screenshots `gp_*.png`): Kiriko
  from the select screen on join; a night fight (kunai killed a zombie); her ofuda healed a hurt villager 8 -> 17.6;
  she died to a skeleton twice and respawned. Lúcio from the hero menu (H at the bed, after setting the respawn point
  there); his heal song healed the villager 7.6 -> 16.2; his rounds killed a zombie at 12 blocks and one at 1; he died
  to zombies and respawned. Save and leave, rejoin: the select screen, Kiriko again. Minecraft mode (G): a log broken
  by hand, 4 planks crafted in the inventory grid by mouse, put in a chest, there after closing and reopening; G back
  to hero mode. The pause menu read OVERCRAFT 0.3.13 · ASSETS 0.3.13 (before this version bump). Not tried: a second
  player, the Nether, boats, water.

### Build 0.3.12 (Lúcio, first playable; a cut-short reload gives no ammo; Suzu cures zombie villagers)
**The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.12): Lúcio's three models (body, first-person arms, his
Sonic Amplifier, from `owm_survey.py --glb` with `tools/clipmaps/lucio*.txt`, straight into `hero_models/`) and his
sounds (`build_asset_pack.py sounds`, `tools/soundmaps/lucio.txt`), then `zip`. An older pack still runs; Lúcio is
then the Minecraft player model and silent.
- **Lúcio, first playable (#37)**, from the select screen like Kiriko. His own Overwatch models, animations and gun;
  his whole kit with the game data's timings; his sounds, songs and lines.
  - Moving: skating 8 ways, his stop, his 4-way jump, the wall ride (left and right; in first person the hand trails
    the wall). His death plays his knock-down's fall.
  - Kit: Sonic Amplifier volleys (4 rounds, 20 ammo), Soundwave (45, a big push), Crossfade (the song changes 0.2 s
    after the press, 0.25 s cooldown), Amp It Up (starts 0.2 s after the press), Sound Barrier (leaps the height of
    its own clip, 625 overhealth to allies in 30 m).
  - Sound: every ability's sound from his Wwise banks (nobody has compared them with the game by ear yet), his songs
    as bars one after another (his own in his head, others' at him), his lines by the game's moments and cooldowns.
  - Not in yet: his ability effects (Soundwave, the round hits, the song auras, the barrier) draw nothing; emotes;
    the wall ride's lean. Crossfade or Amp It Up during a reload plays over its animation while the reload goes on.
- **A reload cut short gives no ammo (#47, the owner's playtest):** a quick melee, Swift Step, Protection Suzu or
  Kitsune Rush during a reload ended its animation but the kunai came back at 65% anyway. Now they end the reload;
  an empty clip reloads by itself once the action has played. Lúcio's melee too.
- **Protection Suzu cures zombie villagers (#49, the owner):** at once, with Minecraft's own cure (its sound, the
  villager's thanks, the Zombie Doctor advancement).
- Actions play over the pose under them, as emotes do: a clip's undriven bones keep it (Lúcio's left-hand
  Crossfade dropped his gun out of view otherwise). Kiriko's kit was played after this and looks as before.
- Filed for later: enemy heroes among the night's spawns (#46), emotes' sounds (#48: Killer Beam).

#### General play of `next` before 0.3.12 went to `main` (fresh client, fresh survival world "next0312", Normal)
- **Kiriko:** joined as her; five kunai at a night zombie (4.49 a hit); a villager healed 8 -> 17.6; Fox Cuddles from
  the wheel; death to the void and respawn in hero mode; leave and rejoin, ult kept (`g12_*`). A zombie hit her
  20 -> 17. G to Minecraft mode: three logs mined by hand, planks, a crafting table placed and opened, a chest crafted
  and placed, an apple stored, closed, reopened: still there (`g12b_22`). The scripted run first slipped on the
  rotten flesh taking hotbar slot 1 (the script, not the mod).
- **Lúcio:** picked from the hero menu mid-game; a night fight against two zombies and a skeleton with their AI on
  (killed the skeleton, `g12_33`; health 18 -> 12.3 from their hits; then a zombie knocked him off the back of the
  sky arena: "doomed to fall by Zombie"); respawned as Lúcio; the heal song healed a villager 10.6 -> 14.8 in about
  2.3 s; a reload cut by a melee kept 16, left alone 20; Sound Barrier gave the villager 42.5 overhealth; wall ride
  on a wall at his left; leave and rejoin as Lúcio (`g12_40`).
- **Lúcio's sounds** (fresh client, world "lucsound"): the harness's list of what the client played: a volley, Soundwave, the
  swap sting with his new song and a Crossfade line, the song's bars back to back, Amp It Up with its line, the
  reload. Switched to Kiriko by her spawn: his song stopped; her kunai, Suzu and Suzu line played.
- **Reload fix and Suzu cure:** played on their branches (their commits list each step: `rl_*`, `sc_*`).
- Not tried: a second player, the Nether, boats, water; Lúcio in Minecraft mode beyond switching.

### Build 0.3.11 (Kiriko's "I'm a glitch" greyed out)
The asset pack is unchanged (0.3.9's works).
- **Kiriko's voice line "If this is a simulation, I guess I'm a glitch" is listed greyed out** in the menu's VOICE
  LINES, with "No, bad Ace!" on hover (the owner).
  - It can't be equipped or heard there.
  - If it was equipped before, that slot is empty, on the screen and on the wheel.
  - Played: the list, the hover note, both clicks, and a loadout saved with it in the UP slot (`vl_*`).
- techniques: when a voice line may play (stimuli, categories, one line at a time).

#### Play before 0.3.11 went to `main`
The owner, for this build only: "skip the full play just this time if the only change is the disabling that voice
line". That is the only change since 0.3.10's general play. What ran anyway, on a fresh client and a fresh survival
world ("next0311"), passed:
- joined as Kiriko;
- five kunai killed a zombie (4.49 a hit);
- a zombie hit her 20 -> 17;
- a villager healed 8 -> 17.6;
- Fox Cuddles from the wheel;
- death and respawn in hero mode; leave and rejoin, ult kept;
- G to Minecraft mode, three logs mined by hand;
- H by her bed opened the select screen; READY.

Not done: the crafting and the chest. The script's slots were off because a zombie's rotten flesh took the first
hotbar slot; it's the script, not the mod (0.3.10's play crafted and stored by hand).

### Build 0.3.10 (voice lines by Overwatch's rules, /giveult)
The asset pack is unchanged (0.3.9's works).
- **Voice lines by Overwatch's own rules, for every hero** (the owner: "automatic voice lines right next to each
  other ... I believe overwatch has a cooldown"):
  - **The data:** each moment's voice stimulus has its own cooldown range, priority and interrupt mode (5,117 read).
    Examples: an elimination line at most every 15 s, multikill 15-20 s, healing 14-17 s, Swift Step and Suzu 10 s.
    The game's automatic chatter can't interrupt; the communication wheel and pings can. There is no cooldown shared
    by all lines in the data or in Blizzard's notes.
  - **Now:** a line plays only once its moment's cooldown has passed and the hero isn't still speaking, unless it's
    a wheel line or a ping, which cuts in.
  - "Ult ready" is no longer said on its own when the ult fills: in Overwatch it's a wheel line.
  - Played: the same script before and after (heal, Swift Step, Suzu, four quick kills with the ult at 95%). Before,
    "ult ready" and the multikill came 0.9 s apart. After, the lines came 3-5 s apart, and none of them on top of
    another.
- **`/giveult [players] [percent]`** (op): fills an ult for testing; on its own, yours to 100% (the owner).
- techniques: Domino cloth's physics sections decoded (model_data, cloth, kiriko_cloth).

#### General play of `next` before 0.3.10 went to `main` (fresh client, fresh survival world "next0310", Normal)
- **Joined:** Kiriko picked on join. The menu reads "OVERCRAFT 0.3.10 · ASSETS 0.3.9" (`g10_*`).
- **Fight**, on a floor in the sky at night:
  - five kunai took a helmeted zombie 20 -> 15.5 -> 11.0 -> 6.5 -> 2.0 -> dead (4.49 a hit through its armour), with
    the kill feed and "Kiriko taunts";
  - another zombie hit her 20 -> 17 -> 14 (37.5 each).
- **Healing:** a villager from 8 to 17.6 under her ofuda ("Kiriko: Healing").
- **Fox Cuddles from the wheel** (T, the right button, up).
- **Killed** (`/kill`), respawned in hero mode. **Save and Leave, rejoin:** Kiriko, hero mode, ult kept.
- **Minecraft mode (G):** three oak logs mined by hand; 12 planks; a crafting table, placed and opened; a chest from
  it, placed; rotten flesh stored, closed, reopened: still there.
- **A bed** placed and used; G back to hero mode; H by the bed: "NEAR YOUR BED: PICK A NEW HERO, OR ESC TO KEEP
  YOURS"; READY: Kiriko. 91 fps.
- **Not tried this time:** a second player, the Nether, boats.

### Build 0.3.9 (emotes and her coat from the game data, ping callouts)
Everything below since 0.3.8. **The asset pack must be rebuilt** (`ASSETS_NEEDED` 0.3.9):
- the emote props are now named by their game ids: `py tools/build_asset_pack.py props <DataTool output>`;
- her ping lines are new: `... sounds <DataTool output>`;
- then `... zip`.

An older pack still runs, without the props or the ping lines, and is flagged in game. The general play of `next`
before the build is at the end of this entry.

- **Her coat moves as Overwatch's does: placed by its hand-animated driver bones (the owner: "The cloth simulation is
  super wonky ... I think the cloths are actually animated by hand too"):**
  - **The data:** no clip keys her 278 `cloth_` bones (2, in every clip). Her model's Domino cloth places each one
    from up to four driver bones with weights. The drivers are her body and 38 coat bones the clips key by hand
    (all 38 in Kneeling and Fox Cuddles; most clips, run and strafe included).
  - **The change:** `tools/cloth_data.py` (new) writes `assets/overcraft/cloth/kiriko.json`. `ClothSim` places each
    cloth bone's rest transform through its drivers, as skinning places a vertex, instead of our free simulation
    (now only the fallback for a model with no cloth data).
  - **Played:**
    - The owner was sent Kneeling and Fox Cuddles, before and after (front at 0.5-7 s, side, back): "spot on ...
      perfect matches".
    - In normal play from the front (`gp_cloth_*`): the coat hangs standing, streams back running, swings wide
      strafing and hangs in front of her mid-jump, as each clip keys it.
    - All 23 emotes re-shot (`ef8`).
  - **Not in yet:** Domino's light physics on top (its settings are in sections not decoded yet). The coat follows
    its drivers rigidly.
- **Emote props from the game data (#4; the owner: "WHENEVER POSSIBLE, ALWAYS TRY TO USE THE REAL DATA"):** every
  prop's placement, timing and motion now comes from Overwatch's own data, with no per-emote code. EMOTES.md has the
  rules; TECHNIQUES.md has how the data was read.
  - **What's read:** each of her emote clips names an animation effect listing what it spawns: which prop, on which
    hardpoint, from when to when in the clip, its own clip, and whether it's thrown. `tools/emote_data.py` (new)
    writes `assets/overcraft/emotes/kiriko.json`. `EmoteProps` plays it: a prop shows in its window, on its hardpoint
    (a bone of hers plus the model's offset), playing its clip at her clip's time, and a thrown one falls when its
    window ends.
  - **What changed from the version placed by eye (the entry that was here):**
    - The skateboard rides under her feet. Her clips move the board's hardpoint bone there.
    - The cat walks in and settles in her lap, with no root-motion shift.
    - The donut is gone at 1.0 s, as she pops it in her mouth (3.3 cm from it then).
    - The pod robot flies in to be patted and flies off, with no lift.
    - The fox plays its outro clip too.
    - Whirlwind's swirl of ofuda papers is in.
    - The wrist "quarter turn" was Blender's bone convention, not the data: removed.
  - **One correction to the data's borrowed hardpoint, checked by contact:** her model lacks the standard weapon
    hardpoint 000A, and Lúcio's copy (turned 180 degrees) held the bubble tea upside down. On the bone itself, the
    straw reaches 3 cm from her mouth at her sip, 7.27 s into the ride (`tools/emote_contacts.py`, new).
  - **The umbrella's hardpoint (02A9) is in no extracted model:** inferred from her clip and labelled so in the data
    file.
  - **The pack:** `build_asset_pack.py props` exports every prop the data names, as `hero_models/prop_<id>.glb`.
    Rebuild the pack's props.
  - **Harness:** `emoteat <s>` holds every emote at a time, for exact frames; `reload` reloads resources; `state`
    reports the emote clip playing. The live `prop` placement command is gone.
  - Played (dev client, a stone platform, every emote held at 0.3/0.7/1.2/2 s, side and back, 3.5/5.5 s:
    `emote_frames.sh`):
    - The board under her feet, the cat in her lap under her hands, the umbrella by its handle, the pod patted, the fox
      hugged, the donut gone at 1.0 s, the mic down beside her.
    - The tea upside down before the contact check, then upright with the straw in her mouth at 7.27 s.
    - The owner was sent the before/after.
- **Her weapons in emotes, from the GeoSetFlags (a critique of all 23 found kunai in her mouth in Laugh, kunai a metre
  away and an ofuda in the sky in Listen Up and Salty, an ofuda through Cheer's heart-hands):** each clip's
  GeoSetFlags (her blend tree's per-clip pose data, read by `tools/emote_data.py`) now hide her ofuda, Suzu and kunai
  when Overwatch does.
  - Kneeling sheathes the kunai at about 1.6 s.
  - Laugh's kunai is gone.
  - Sign: Thanks shows what it is, sign language, without a stray ofuda.
  - Partial clips (Listen Up, Salty, Mic Drop) play over the pose under them, so the bones they don't drive (her
    weapons) stay in her hands instead of at her feet.
  - A weapon piece no wrist holds in a clip with no flags (Listen Up's and Salty's parked ofuda) isn't drawn: ours,
    until their hand layers are read.
  - Played: those emotes before and after, frame by frame.
- **Her coat in emotes:** the coat simulation restarted every frame of an emote (its time came from a clock another
  pose call had already advanced), so it never fell or folded; it has its own clock now. With it moving, the floor
  constraint holds it on the floor.
  - Measured (dev `state` clothLowest, `clothfloor on|off`): Kneeling, Friendly Kitty and Fox Cuddles put the coat
    0.50, 0.66 and 0.54 m under the floor with the constraint off, and 0.02 m (on it) with it on.
  - Before the clock fix the reading never moved (no simulation at all).
- **Pings call out (#40):** her ping lines from the game data, heard by her team.
  - A ping on a spot: "Over there!"
  - On an enemy: "Enemy here" (or "Got one here", "Enemy spotted").
  - A double press's warning: "Heads up!" (or "Watch here", "Keep an eye out"). It cuts the first press's line
    short.
  - At most one line a second.
  - Played with subtitles on (`ping_test`, `ping_warn2`): "Kiriko: Enemy here" on a zombie, "Kiriko: Over there!" on
    the floor, and a double press showed the red warning and "Kiriko warns". Needs the pack's sounds rebuilt.
- **Player chat as Overwatch's match chat in hero view (round 8 #5's rest):** "NAME (Hero): text" where Minecraft
  writes "<NAME> text", as callouts already read; plain player chat only (not /say, /me, whispers, team messages), the
  hero when the sender is loaded with one picked. Lines keep the form they arrived in. Played: "Kiriko (Kiriko): Group up
  at the gate" in hero mode, "<Kiriko> now in minecraft mode" in Minecraft mode, both kept after switching back
  (`chatf`); on LAN the second client's message showed as "Viewer (Kiriko): hello from the viewer" on the host
  (`mpc`), and the Viewer saw the host's Skateboard and Donut Break props (`mpc2`). Harness: `chat <text>`.
- **Emote props (#4: "the bike, the skateboard... aren't in yet"):** Donut Break and Sweet Treat hold Overwatch's
  donut, Mic Drop the mic, Skateboard the board under one arm and a bubble tea in the other hand, each on her hand's
  weapon bone so her own emote clip moves it; her kunai and ofuda are put away meanwhile. The props are Overwatch's own
  models from the player's pack: `py tools/build_asset_pack.py props <DataTool output>` (new; the 0.3.7 pack works,
  just without props). Found by rendering every emote's models (`tools/owm_previews.py`): ten emotes carry models,
  these four are held props; the rest are effect cards and cones (Whirlwind, Rainy Stroll's umbrella and Friendly
  Kitty's cat, which move by clips of their own, are next). Played: all four from the wheel, two moments each (`pe`,
  `st`, `pr1z`); before the weapons were put away the donut sat beside her ofuda (`pr1z`), and Mic Drop's mic was in
  the wrong hand at first (`md`).
- **Smoother HUD text** (round 8 #7's rest, "the jagged glyph edges"): Minecraft samples every font texture nearest,
  for its pixel font; the HUD draws Overwatch's faces shrunk about 2x from their raster, and nearest sampling left
  stair steps on their diagonals. The HUD's fonts (`overcraft:hud*` only) are now sampled linearly
  (`HudFontTextureMixin`). Played: the HUD name and key labels at 10x before and after (`font_before`, `font_after`:
  the edge pixels changed, the stair steps softened); the Options title, tabs and ult icon at 3x (`font_opts`): crisp,
  not blurred. Minecraft's own text is untouched.

#### General play of `next` before 0.3.9 went to `main` (fresh client, fresh survival world "next039", Normal, 1920x1080)
- **Joined:** Kiriko picked on the select screen (`g9_00_select`, `g9_01_joined`: 250/250, ult 0). The pause menu
  reads "OVERCRAFT 0.3.9 · ASSETS 0.3.9" (`g9_14_menu`).
- **Fights and deaths** (`g9_02`-`g9_08`):
  - A helmeted zombie hit her for 3 health each (37.5 of 250), down to 0. She died to it twice, once off the edge of
    a floor ("doomed to fall"), and drowned once in Minecraft mode. Each respawn was in hero mode, health full, ult
    kept.
  - On a still zombie, kunai took it 20 -> 15.5 -> 11.0 -> 6.5 -> 2.0, then dead on the fifth: 60 damage (4.8), less
    its armour (2 natural + 2 helmet) by vanilla's formula, 4.49 exactly. Kill feed "KIRIKO > ZOMBIE", ult to 58%.
  - Two harness traps on the way, not the mod: `tp ... facing` doesn't steer the client's aim (the kunai went at the
    sky), and `primary_fire` is her ofuda (the right button), her kunai `secondary_fire`.
- **Healing:** a villager hurt to 8, held ofuda on it: 17.6.
- **Emote from the wheel:** T held, the right button to its emotes, the mouse up to Fox Cuddles, T released. The
  camera swung round, she knelt and hugged the fox, and the coat lay as its drivers place it (`g9_10`-`g9_13`).
- **Save and Leave, rejoin:** the select screen on join ("ESC KEEP HERO"), Esc: Kiriko, hero mode, ult 80% kept
  (`g9_15`, `g9_16`).
- **Minecraft mode (G) at a player's pace** (`g9_17`-`g9_32`):
  - three oak logs mined by hand, picked up;
  - 12 planks from the inventory's 2x2 grid; a crafting table; placed and opened;
  - a chest from the 3x3 ring; placed; two eggs put in; closed, reopened: still there;
  - her own arm held the crafting table; eggs thrown with the use key.
- **Changing hero mid-game:** a bed placed and used ("Respawn point set"), G to hero mode, H: "NEAR YOUR BED: PICK A
  NEW HERO, OR ESC TO KEEP YOURS", READY: Kiriko again (`g9_33`-`g9_36`). 74 fps.
- **Not tried this time:** a second player on LAN (last played for 0.3.8's chat and emote props), the Nether, boats.

### Build 0.3.8 (the owner's answers: notable pings, body shadow, her arms in Minecraft mode; the two batches below)
Both batches since 0.3.7, below. The asset pack is unchanged (0.3.7's works). Play of `next` before the build: at the
end of this entry.

#### Second batch
- **Pings on notable things (#40, the owner: "dropped items, villagers, structures (unless you're close/inside
  them), etc."):** a blue ring with the thing's icon and its name under it, the distance over it, your own with
  "CANCEL [key]"; teammates see it too, by name even when too far away to have the thing loaded. Dropped items (their
  icon and count, followed, gone when picked up), creatures that aren't enemies (villagers by trade, pets, animals,
  golems, a mob face or spawn egg; followed), vehicles, notable blocks (chests, barrels, shulker boxes, ores,
  spawners, vaults, portals, beds, workstations, beacons, bells, suspicious sand: the `overcraft:notable_pings` block
  tag, data-pack extendable), and generated structures seen from outside them (the server knows structures: a spot on
  or within 2 blocks of a structure's piece, with the pinger more than 24 blocks out of its bounds, is that
  structure's ping: "VILLAGE" with a bell, "STRONGHOLD" with an eye of ender, every vanilla structure named). Within
  24 blocks of one, or inside, a spot is a spot. Pinged things get an outline in their ping's colour. Ping reach 120 to
  256 m; enemies are hostile mobs, enemy players and mobs after a player (a cow is a notable thing, not an enemy). The
  enemy marker shows the mob's face where there is one (it showed an initial). Picking is a cone round the crosshair,
  wider for enemies (Overwatch's pings are "more sensitive to heroes than objects", the wiki), capped far away (a
  village ping took a cow by the house aimed at). Double press 0.4 to 0.35 s (Overwatch's default, the wiki).
- **Ping key:** Overwatch PC's defaults are middle mouse and G; G is the hero mode key here, so middle mouse,
  rebindable (Options > Controls > Ping), as it was.
- **No reload bar (the owner: Overwatch shows only "13|15" until the ammo is back):** the weapon panel's white fill
  and the dimmed count are gone; the count jumps when the ammo returns. The ammo point is the game data's (her weapon
  graph 0x2171 waits reload time x 0.65, then the rest of the animation: 0.845 of 1.3 s), matching the patch notes.
- **Hero mode health:** a full food bar no longer heals a hero on top of Overwatch's own passive healing (the
  `naturalRegeneration` rule as the hero's food tick reads it).
- **Her body casts its shadow (the owner's answer to #11):** the sun's (the moon's at night) direction, no lower than
  40 degrees, straight down out of the sky's light; laid on the ground under her, step by step (a shadow over a ledge
  stops at its edge), fading as she rises; no blob under her. Drawn once wherever its triangles overlap (two passes:
  mark, then darken; one pass speckled), from a coarser copy of her mesh: 0.45 ms a frame (84 to 80 FPS here), where
  her full mesh twice cost 6 ms (84 to 47).
- **Her arms in Minecraft mode (the owner: "Kiri's actual arms, but have kunai replaced with the block/item she is
  holding"):** her view model, props put away, the main hand's item gripped in her kunai hand and the off hand's in
  her ofuda hand (the owner's idea too: a shield, food, a torch there), each as Minecraft's players hold theirs (the
  third-person grip) on her hand bone, so a swing moves it; no bigger on screen than her kunai (a shield or a block
  less). A swing (attack, mine, place) turns her arm in a chop toward the crosshair. Eating, drinking, a drawn bow,
  a raised shield, a map, a loaded crossbow, the spyglass: Minecraft's own animation, her arms back after. A setting,
  **Options > HERO > Hero arms in Minecraft mode** (on by default), gives Minecraft's arm in her colours instead.
- **First-person arms 1.1 to 1.4 times their size** (the owner's screenshot at Overwatch's FOV 103, default weapons:
  the ofuda fingertip, kunai tip and kunai hand all sat about 1.27 times as far from the middle there).
- **Talisman paper white (the owner: "the same color as the white base of the ofuda texture"):** Blizzard's baked
  shade taken out of both faces as the model loads (each row's paper brought to the plain paper above the seal; ink,
  seal and grain kept): the backs read as white paper, not grey slabs. Only on the player's machine, from their pack.
- **The perk choice in Overwatch's layout** (the owner's screenshot, measured): two black discs under the crosshair on
  a dark band, an orange bracket round each one's outer side, its mouse button under it, the name in orange and the
  text in a navy box beside it.
- **The emote ends on any movement key** (it ended only when she moved: walking into a wall kept her kneeling), for
  everyone watching; the orbit starts from the side with room (facing a wall, it was squeezed against her face).
- **F5 can't reach first person during an emote**, now at the source (Options.setCameraType): putting it back each
  tick left first-person frames between the key and the next tick (counted: 146 frames in 18 presses with the hold
  off, 0 with it on).
- **The Options list scrolls** above ESC BACK and RESTORE DEFAULTS (its last rows, CHANGE HERO and MINECRAFT MODE, ran
  under them at 1080p), with a scrollbar.
- Harness: `scroll`, `emotef5 on|off`, `shadows on|off`, `swing`, `held`, `heldmax`, `heldscale`; `state` gives the
  first-person frames counted during emotes; `timing` gives the shadow's share.

Played (fresh worlds, 1920x1080; screenshots in `run/screenshots/`):
- Pings, creative, a plains village: from 100-142 m a house: "VILLAGE" with the bell (`ping_vil_05`); from inside the
  village, a house: a plain spot (`ping_in_05`); on a platform: a dropped diamond ("DIAMOND X3", followed), a librarian
  (her face, "LIBRARIAN"), a zombie (red, its face), a cow ("COW", blue), a chest, diamond ore (`plat_sheet`); double
  press: the warning; the item killed: its ping gone (`crops2`); pinging my own chest ping again: cancelled
  (`cancel_sheet`). Rebound to P on the Options screen: P pinged, the label read "CANCEL P" (`crops4`); back to the
  middle button, saved. A fresh generated world: a real village 96 m off over the water: "VILLAGE" (`hp_04_vping`).
- LAN, a second client ("Viewer", Kiriko): the host's librarian ping showed on the Viewer's screen (pinned to its
  edge when facing away, `mp1`; in view, `mp_view_02`); 150 m away, out of the item's tracking range: "DIAMOND" at
  127 m by name (`mp3`). The host knelt; the Viewer saw the kneel, and on the host's G saw her stand (`emo2`).
- Emotes: in a sealed pool on the bottom, in one-block water (the Viewer saw it, W ended it), on a stair step (the
  orbit from the front, `water2`, `water3`, `stair`); facing a wall: the orbit from the side, W into the wall ended it
  (`wall`). F5 x6 during three emotes, twice: the orbit held every time (counts above).
- Health: hero mode, full food, 6 damage: held 14 for 4.5 s, then Overwatch's regen to 20 in 3 s; Minecraft mode:
  15-20 in 2.5 s, as vanilla.
- Reload: 3 kunai, R: "12|15" white through 0.8 s, "15|15" at 1.05 s, no bar (`rl_crops`).
- Shadow: morning, noon, afternoon (`shadow1`), at a ledge (stops at the edge), from a stair, at night, under a roof
  (`sh2b`, `sh_cases`); speckled before the two passes (`shadow_zoom`), even after (`shadow_zoom2`, `sh3z`).
- Her Minecraft-mode arms: every item tried both hands: sword + shield, torch + bread, bow + apple, stone + torch,
  pickaxe + planks, steak + totem (`hd`); a pickaxe mining sand and planks placed (`hp_mc`); eating bread and raising a
  shield: Minecraft's animation, then her arms; the sword's swing frame by frame (`swing2`, `swing3`); the setting off:
  Minecraft's arm and sword; on again: hers (`set34`), saved.
- Perks: `/overcraft perks @s 2`, LALT: the new layout (`perk_ours`), LALT + left click took Urgent Care (`perk_picked`).
- The paper on the select screen, before and after (`sel_paper_before`, `paper_after`).
- The whole build in a fresh survival world: join, a zombie killed with kunai (kill feed, `hp_02_fight`), Hunger 255:
  held at 8, a chest opened with F in hero mode and right click in Minecraft mode, killed and respawned in hero mode
  (`hp_die`), saved and left, rejoined: still Kiriko, ammo kept (`rj`), a skeleton at night (she took arrows, 16 to
  9.6, and killed it).
- The real mouse: the game window still can't be brought forward from here (the harness's mouse goes through
  Minecraft's own turnPlayer). The F5 frame seen once last batch: reproduced and fixed (above).

#### General play of `next` before 0.3.8 went to `main` (fresh survival world "next038", normal terrain, 1920x1080)
- Joined, Kiriko picked from the select screen (`n_00_join`). A helmeted zombie on a stone platform at sea: it hit her
  once (250 to 200), three kunai killed it, kill feed and ELIMINATED (`n_01f_fight`). (Two earlier zombies by the
  spawn village were killed by its iron golem and one burned in the sun: moved out to sea for a clean fight.)
- Healing: a villager hurt to 8, held Healing Ofuda on it: 17.6 (`n_02_heal`).
- Minecraft mode at a player's pace, empty inventory: punched three oak logs down by hand, picked them up; the
  inventory's 2x2 grid: 12 planks (`s_03_planks`), a crafting table (`s_04_table`); placed it, opened it, a chest from
  the 3x3 ring (`s67`); placed the chest, put 3 cobblestone in, closed, reopened: still there, and the block data says
  so (`s910`); two cobblestone placed stacked (both checked).
- H by a bed that wasn't hers: "Go back to your bed to change heroes" (`n_03_h`); F on the bed: "Respawn point set";
  H: the select screen; Kiriko again. Killed: the death screen, Respawn: at her bed, in hero mode, ult kept
  (`n_07_bedrespawn`).
- Save and leave, rejoin: the select screen on join as before, Esc: Kiriko, hero mode, ult still full
  (`n_08_rejoin`). Kitsune Rush: the gates and the path; Protection Suzu: thrown, its cooldown 13 (`n3`).

#### First batch (hunger, the emote camera, Heroic default)
- **Hero chat's team channel icon** (round 8 #5's rest, the owner's frame `o2`): a team line (callouts, "Too many
  messages!") starts with a three-person icon in team blue, its text after it; wrapped lines start under the text,
  as Overwatch's do, where Minecraft indented them one space. The icon is ours (`tools/gen_chat_icons.py`, in the
  jar's `font/chat_icons.json`): Overwatch's isn't in the UI texture dump (searched by shape against `o2`).
  Measured at 1080p against `o2`: the icon 19 px wide (theirs 19), 12 tall (13), 2-3 px right of theirs; the text at
  x 89-90 (90). The first try drew the icon as boxes: the hero chat face was forced onto every glyph
  (ChatLinesMixin now replaces only the default font). Played: five T taps and a long `/say` in a fresh world
  (`chaticon_1080`, `chaticon2_1080`, `chaticon3_1080`); plain orange lines wrap flush, no icon.
- TECHNIQUES.md: tonight's lessons (emote clip chaining, Fabric's info bar halves, outlines for custom geometry,
  glyph fonts in chat, harness buttons and timing).
- **Hunger in hero mode (#43, the owner's call 2026-10-27):** it burns as in Minecraft down to 4 of the bar's 10 (8
  food points) and no further, so a hero never starves under the hidden food bar. A hero already below that (hungry
  when they switched with G) stays where they are and doesn't starve. Minecraft mode and eating are Minecraft's.
  (Minecraft's own regeneration on top: turned off in the batch above.)
- **The emote camera orbits (the owner: Overwatch's camera turns freely while emoting):** the view pulls out of her
  eyes and swings round to her front over half a second (2.5 blocks out, round her middle, from a little above), and
  the mouse then turns it all round her and over and under her (-60 to 80 degrees), pulled in where a block's in the
  way as Minecraft's third person is. Her aim, and how everyone sees her, don't move; the emote over, the view is back
  in her eyes looking where she looked, in the view she had (F5's comes back). She isn't drawn while the camera's still
  inside her head (her ofuda filled the first frames), and the crosshair and ofuda counter only show in first person,
  as Minecraft's crosshair (they sat on her belly). Switching modes with G ends an emote on every screen (she knelt on
  in Minecraft mode, the camera still orbiting). F5 mid-emote can't take the view into first person (it would leave
  the orbit with nobody drawn in it); the emote over, the view F5 left is back.
- **Heroic is the only emote equipped by default** (the owner); the other three slots start empty.
- Harness: `mouse` goes through Minecraft's own `MouseHandler.turnPlayer` (`MouseHandlerInvoker`), so the wheel's
  pointer, the emote camera and the view turn the real way; `state` gives the emote camera, food and saturation.

Played (fresh worlds, 1920x1080; screenshots in `run/screenshots/`):
- Emotes, survival jungle: the wheel's emote page shows HEROIC up and three empty slots (`emotecam_01_wheel_default`);
  Heroic: first person, then her back, her side, her front, no frame inside her (`emotecam2_swing_steps`); the mouse
  took the camera to her right, her back, under her (`emotecam_sheet_orbit`), her yaw 0 throughout; the emote over,
  first person at yaw 0 pitch 0 with the crosshair back (`emotecam2_end`, `end_02_centre`). The loadout's Emotes tab:
  HEROIC and three "-"; Kneeling put on the right slot and saved (`lo_03_emotes`). Kneeling looped 5 s with the camera
  orbited, then W: first person, she walked along her own facing (`emotecam2_kneel`). From F5: the emote, then F5's
  view back (`emotecam2_f5`). In a leafy jungle canopy the camera's pulled in to her waist by the leaves in front, as
  Minecraft's F5 is against a wall: left as is. G while kneeling (`g_01_after_g` before the fix, `g2_01_after_g`
  after): the emote ends, first person, the mouse turns her again. F5 three times mid-kneel: the orbit view stays at
  every press (`f5d_sheet`, `f5b_sheet`); once, in a world just made, one frame between presses showed first person
  with the orbit's angle (`f5mid_sheet`), not seen again in two repeats.
- Hunger, Normal: Hunger 255 in hero mode took the bar 20 to 8 in 2 s and held it at 8 for 14 s; G to Minecraft mode:
  on to 0, starving a point every 4 s (20 to 15, timed); G back at 0: no starving for 20 s, Overwatch's regeneration
  healing to full 6 s after the last hit. Four bread in Minecraft mode: 0 to 20; G and Hunger 255 again: 20 to 8 and
  held (`hunger_02_ate_minecraft_mode`, `hunger_03_hero_floor_8`).
- A fight at night on a flat world: kneeling, a zombie walked up and hit her, its knockback ended the emote (camera
  back); she died to it once doing nothing, respawned, and killed the next with kunai (kill feed and ELIMINATED,
  `fight4_01_after`). Two earlier deaths were my own: a `/fill` that cleared the blocks under her before the floor
  went in ("standing on air"), then a respawn over the same hole.
- Not tried: a second player watching an emote end on G (the end goes out the same way an emote's start does, which
  was played on LAN), the real mouse (the desktop couldn't bring the game window forward; the harness's `mouse` now
  goes through Minecraft's own turnPlayer instead), emoting in water or on a slope.

### Build 0.3.7 (the communication wheel, pings, emotes; Kiriko's HUD to the owner's frames)
Needs the asset pack rebuilt (`build_asset_pack.py sounds`, `fonts`, and Kiriko's model with her emotes:
`tools/owm_survey.py ... --glb --keep=tools/clipmaps/kiriko.txt --emotes=<extracted>/Unlocks/Heroes/Kiriko/Emote`,
after DataTool's `extract-unlocks <out>/Unlocks "Kiriko|voiceline=*"` and `"Kiriko|emote=*"`).
- **The communication wheel (#3), for every hero** (`dev.overcraft.comms`, `tools/reference/comms-plan.md`, the
  owner's spec and screenshots in `comms-reference.md`):
  - Hold T: the view dims, eight callouts round a ring (NO, HELLO, NEED HEALING/HELP, GROUP UP, ULTIMATE STATUS, NEED
    HELP, SORRY, THANKS), the VOICE LINES / EMOTES tabs at the sides. The mouse moves a pointer, not the view; release
    T to play the callout under it, nothing from the centre. A quick tap of T: "Good job".
  - A callout: a team-blue chat line ("Kiriko (Kiriko): I need healing!") to teammates at any distance, and the
    hero's own line in the world (her set: No, Hello, Healing, Group Up, Assistance Required, Sorry, Thanks; the
    ult's Charging / Almost Ready / Ready with the charge in chat). Four in 8 s, then "Too many messages!".
  - In hero mode chat moves to Enter (Overwatch's), T being the wheel's.
- **Voice lines (#5):** DataTool's voice-line unlocks by name (41 for Kiriko, "Tarot Reading" with all its cards);
  the wheel's voice page (left click while holding T): the four equipped at the compass points; VOICE LINES in the
  Overwatch menu equips them (right click: hear one).
- **Emotes (#4):** her 23 emotes from DataTool's emote unlocks, exported onto her model; the wheel's emote page (right
  click); the same screen's Emotes tab equips four. The view goes to third person meanwhile. Their props (the bike,
  the skateboard...) aren't in yet.
  - How they play is found from the clips' poses (`EmotePlan`): a one-shot (Cheer, Laugh, Heroic, Thanks...) starts
    and ends in her stance, plays once, and she's back in first person; a dance or a kneel goes in, then loops its
    loop until she moves or acts. The first try played every clip of an emote in id order, the last looping: that
    order holds Overwatch's additive layers and the prop's own clips, so after Cheer she sank to the waist with her
    arms out, for good (found playing on LAN: the second player saw it too).
- **Heroes get outlines:** a hero pinged as an enemy got the red ring but no red outline (found on LAN: our hero models
  are custom geometry, which has no outline of its own), and the Glowing effect or a spectator's view didn't outline
  them either. Their shape now goes into Minecraft's outline pass as vanilla's dragon fireball does.
- The Emotes tab's hint no longer offers "right click: hear it", and "ISN'T THIS FUN" has its apostrophe back.
- **Minecraft's locator bar is hidden in hero mode** with the rest of its bars: each other player's dot (a pink or
  team-coloured square beside the ult meter, found on LAN) came from the info bar's foreground, which Fabric names
  apart from the bar.
- **Played on LAN with a second client** (before the fixes above, then again after): callouts reach teammates and
  not the other team, both ways (Red vs no team, then both teamless); pings and emotes seen by the other player; an
  enemy ping on a player (ring, portrait, "KIRIKO", now the outline); Cheer, Heroic, Choreography, Orion Dance and
  Kneeling watched from the other client (`fix_v_*`, `out_*`).
- **General play of `next` before main** (fresh client, fresh survival world, savanna, Normal; `gp_*`): picked
  Kiriko on the select screen; at night zombies hit 3 a hit and skeleton arrows 2 to 4, the night swarm killed her
  twice (death screen, respawn with the kit and ult kept); kunai 60 a hit, quick melee 40 (39 through a zombie's
  armour), reload 11 to 15; Protection Suzu heals her 80 at her feet and forward (two misses at first were the
  harness turning the view and throwing in the same tick: the server threw at the old pitch); Healing Ofuda on a
  hurt villager 10 to 19.6; Swift Step to it (7 s cooldown); Kitsune Rush cast with its torii gates; wall climb up
  a 7-high wall, cancelling a reload (ammo stayed 10); swimming; a minor perk picked with the click throwing
  nothing; T tap "Good job", a ping; Save and Leave, rejoin through the select screen. Minecraft mode (G): punched
  acacia logs and dirt by hand, crafted planks, a crafting table and a chest by clicking the grids, placed them,
  pillared out of a hole with dirt, stored logs in the chest and found them there on reopening; G back to hero
  mode; H away from a bed: "Go back to your bed to change heroes".
  Not tried this time: a tamed wolf as the ally, lava, ladders, boats, the Nether, eating. Seen once and not
  reproduced: 112 HP lost between leaving a pool and opening the perk menu (no damage message; the same steps
  again lost nothing). Found: vanilla's saturation regeneration and hunger still run in hero mode with the food bar
  hidden (#43).
- **Pings (#40):** the middle button pings the spot under the crosshair (a blue diamond, its distance, your own with
  a leader line to "CANCEL [key]"); a double click makes it a warning (a red circle); an enemy gets a red ring that
  follows them with their portrait (a mob: its initial) and name, and a red outline. Teammates see them. Aiming at
  your own and pressing again takes it down.
- **Kiriko's HUD to the owner's own Overwatch frames** (critique round 8, `critique-2026-10-27-round8.md`): the health
  block's position, pips, "+" box, level box and plate; the portrait's glowing border; the weapon panels; the mouse
  icon; the ult meter's inner ring and number; text without offset shadows; the volley bar; the ability icons.
  Hero chat in Overwatch's chat face (BlizzardGlobal), wrapping as Overwatch's does. The perk-waiting state is
  Overwatch's orange "[LALT] SELECT PERK" bar.
- **#9 closed:** death, deep water, the climb's top, the ability clips all play.
- Played through the dev harness (captures `wheel_*`, `loadout_*`, `ping_*`, `r8after_*`, `chatwrap2`). Not yet:
  real mouse and keys, a second player receiving callouts and pings, the first-person hands (round 8 #1: waiting on
  the owner's screenshot with the default weapons).

### Build 0.3.6 (the owner's night list, Kiriko first)
- **Suzu: no gold ring on the ground (#22).** The owner: "the golden ring *shouldn't* be in this, since there is not
  that in ow". The game data has a 5 s gold ring decal (6089) but Overwatch shows none in play; gone. The burst itself
  stays (the white-blue wave on the ground, the flower, the glow on those it touches).
  - Before (`suzu_ring_old_1s`, `_3s`): a gold ring round the villager at 1 s and 3 s. After (`suzu_new_*`,
    `suzu_frames`, frozen and stepped 2 ticks at a time): the burst, then nothing on the ground.
- **Perks also come passively, a point a second** (the owner: "1 point a second if nothing is being done. But
  naturally, killing should be much much faster"): a zombie's 250 points are four minutes of it. Played: 20.2 points
  in 20 s standing still.
- **Changing teams** (the owner: "a good easy way for players to change teams" and a game rule for non-operators,
  on by default):
  - CHANGE TEAM in the Overwatch menu: No team (everyone together), Blue, Red (made on first use, friendly fire off,
    as in Overwatch) and any other scoreboard team; yours marked. `/overcraft team join <team>` / `leave` too.
  - `/gamerule overcraft:allow_team_change` (default true): off, only operators may change teams.
  - `/overcraft`'s other commands are still for operators only.
  - Played: the menu and picker (`team_menu`, `team_screen`), Red then Blue by menu and command (the scoreboard
    agrees). A second client (Viewer, not an operator, LAN without commands): joined Blue with the rule on;
    `/overcraft reset` refused; with the rule off, both the command and the menu refused with the explanation in chat
    (`viewer_team_refused`).
- **A wall climb interrupts the kunai reload (#42, the owner).** Reproduced on 0.3.5: 3 kunai, R, a climb 0.1 s later:
  the ammo came back (12 to 15) partway up the wall, the reload clip playing through the climb. Now the climb stops
  it (the clip fades out, `reload_cancel`): 12 stay 12; an empty clip starts reloading again at the top (0 to 15
  0.85 s after).
- Pings, the communication wheel, voice lines, emotes and sprays: the owner's spec and screenshots are written up in
  `tools/reference/comms-reference.md` (#3, #4, #5, #40 pings, #41 sprays).

## 2026-10-26

### Build 0.3.5
Works with asset pack 0.3.4 (the perk icons are already in it).
- **Perks (#36, the owner: "The charge bar for perks aren't working. like it isn't charging").** The blue line under
  the name is Overwatch's perk level bar; ours was drawn at a fixed length and perks didn't exist. Now Overwatch's
  perk system (`tools/reference/perks.md` has the sources):
  - Progress: a point per point of damage dealt or healing given, with the ult charge's limits (none during Kitsune
    Rush, none for the Medic self-heal), none passively; the rate ramps from 3 minutes of play as the hero to double
    at 7 (the wiki).
  - Level 2 at 1900, level 3 at 4800 (the wiki's numbers for Kiriko; from the start, ours).
  - Hold Left Alt while a perk waits: the two choices, picked with the left or right mouse button (Overwatch's
    keys; a new "Choose a perk" hero control). A pick is for good; the click that picks fires nothing.
  - The HUD: the box at the bar's start shows the level; the bar fills blue toward the next level, goes full and
    orange with a "PERK READY" tab while a perk waits, and a chime plays at each level (ours). Picked perks show as
    white discs above the weapon panels.
  - Kept through death, leaving and rejoining, and per hero (swapping back restores them, as in Overwatch).
  - `/overcraft perks [players] [level]` (operators) sets the level with nothing picked, for testing.
  - Kiriko's perks: Urgent Care (ofuda 50% faster to allies below half health), Fortune Teller (kunai hits send 2
    ofuda to an ally in front), Ready Step (Swift Step: +40% attack and reload speed for 3 s), Foxtrot (Suzu: allies
    +30% speed for 4 s).
- **Hero-mode chat is orange**, like Overwatch's match chat (the owner). Text with a colour of its own keeps it (red
  errors); Minecraft mode's chat is unchanged.
- **Played** (a fresh flat survival world, through the dev harness's input: key presses and mouse buttons through
  Minecraft's own handlers; screenshots `perk_*`, `chat_*`, `mc_*`, `rejoin_*`):
  - Reproduced on 0.3.4 first: kunai volleys took the ult charge from 11 to 1263 and the line didn't move
    (`perk_old_before/after`).
  - Kiriko picked on the select screen. Husks killed with kunai: the bar at about 40% after 3 (750 of 1900).
  - A slime killed her mid-run; after the respawn the bar was where it was.
  - Level 2 by kills: orange bar, "2", PERK READY. Alt showed the minor perks.
    - The first pick by left click also threw a kunai (13 to 12): the menu closed under the held button, which
      then fired. Fixed; the next pick (right button) left the ofuda at 10.
    - The cards sat on the ofuda counter: moved up above the crosshair.
  - Urgent Care: the first ofuda to a villager at 4 of 20 health flew at 1.348 blocks a tick (27.0 m/s); to one at
    full health 0.899 (18.0).
  - Level 3 by kills. Save and Leave, a restarted client, rejoin: level 3, Urgent Care kept, the major perk waiting.
  - Foxtrot (right click): the villager's speed 0.5 to 0.65, back to 0.5 by 4.8 s; Kiriko's own unchanged.
  - `/overcraft perks @s 3`, then Fortune Teller and Ready Step through the menu.
    - Fortune Teller: one kunai on a husk healed the villager behind it from 4 to 5.92 (two ofuda of 12); her ofuda
      ammo stayed 10.
    - Ready Step: kunai held 2.5 s threw 6 without a step, 8 right after Swift Step (one per 0.36 s).
  - G to Minecraft mode: plain HUD, Alt does nothing; placed 2 dirt (8 to 6), placed and opened a chest, opened the
    inventory; chat there stays white. Hero-mode chat orange, idle and while typing; a red line stays red.
  - Not tried: real mouse and keys (all of this went through the harness), mining by holding the button (Minecraft
    only keeps mining while the window has the mouse, which it didn't), crafting, a second player, swapping heroes
    (only Kiriko is playable), the ramp in play (unit-tested), the chime by ear.

### Build 0.3.4
Its asset pack must be rebuilt (`py tools/build_asset_pack.py ui "E:\Overwatch Archive\extracted\154088"`, then
`zip`) for Overwatch's melee fist in the kill feed. An older pack shows our own fist there instead.
- **Kill feed icons (#33, the owner's call):**
  - Her weapon fire shows no icon, only the ">". (Kiriko's kunai are her weapon's secondary fire in Overwatch; her
    primary, the ofuda, can't kill.)
  - Abilities show their icon. Melee shows Overwatch's Quick Melee fist (UI texture `E613`, now in the pack).
  - A headshot adds a small red target after the icon, in the crit hit marker's red. The wiki's Elimination Feed
    page describes Overwatch's as "a small red target". It isn't among the UI textures extracted so far, so this
    one is ours.
  - A mob's kill still shows a fist, a death with no killer a skull.
  - Played with tagged husks and real throws: a body-shot kunai kill, a headshot kill, a melee kill, a husk killing
    her, and /kill (`r15_new3_*`, `r15_new2_*`).
- **Found on the way:** a killing headshot was marked only after its damage, so the kill feed and Voice's "headshot
  elimination" line never saw it. The kunai now marks the hit first.
- **Kunai and Suzu hit things the way arrows do (#34):**
  - End crystals: the kunai hurts anything that isn't a creature with its damage, so boats and minecarts take damage
    and paintings break too. Suzu hits them for no damage, as a snowball does, and bursts there.
  - Both are in Minecraft's impact_projectiles tag now, so they break chorus flowers and decorated pots, as arrows
    and snowballs do.
  - Both press wooden buttons. A button has no collision box, so the hit lands on the block behind it; the button
    in front of the face hit is pressed when the hit point is on it.
  - Targets, bells and the rest already reacted: both projectiles pass block hits on to Minecraft.
  - Played, the same lanes before and after the change: an end crystal, a wooden button, a target block, a
    decorated pot and a chorus flower, each 5.5 m ahead.
    - Before: nothing happened, except that the kunai powered the target.
    - After, for both kunai and Suzu: the crystal exploded, the button pressed, the target powered, and the pot and
      the flower broke.
    - A stone button stays unpressed by a kunai, as by an arrow.
  - Not tried: boats, minecarts, item frames, bells.
- **Fall damage in hero mode again, from the hero's own safe height (#35, the owner's call):**
  - Kiriko's safe height is her climb height, 8.3 m (Minecraft's is 3 blocks). A fall counts from the highest point
    reached, so climbing a wall starts it again, as a ladder does.
  - An ability can make a fall safe: the hook for Winston's leap and Juno's glide later; Kiriko has none.
  - CLAUDE.md is updated.
  - Played in a fresh flat world, with natural regeneration off, walking off stone pillars:

    | Fall | Damage expected | Health after |
    |---|---|---|
    | Minecraft mode, 10 blocks | 7 (Minecraft's) | 13 |
    | Hero mode, 8 blocks | none | 20 |
    | Hero mode, 12 blocks | 3 | 17 |
    | Hero mode, 20 blocks | 11 | 9 |

    - She caught a wall after a 3.1 m fall and climbed to a top 17.3 m up. She took 8 damage, counted from the top;
      the two falls added up would have been 12.
    - Swift Step to a villager after 11.7 m of fall: unhurt (the teleport ends the fall).
    - 30 m with no catch: she died, as Minecraft's 23-block fall kills Steve.
  - The old build took no damage from 20 blocks in hero mode.

### Build 0.3.3
Its asset pack must be rebuilt (`py tools/build_asset_pack.py sounds "E:\Overwatch Archive\extracted\154088"`, then
`zip`). An older pack still works, with a silent Victory.
- **Victory sounds (#18):** the Ender Dragon's death now plays Overwatch's own. The match announcer says "Victory."
  (voice set 001D, file A8C8), over the match-end music's victory sting (graph 0D3B, chain B's fallback: 2B0DE6,
  8.76 s). Both were identified in tools/reference/sounds-round8.md and are now in the sound map. They play in the
  head, in stereo.
  - Played: in the End, a dragon at 3 health hovering 14 m away, kunai until it died. `heard` lists
    `announcer/victory/0` and `music/victory/0`, both in the head, as VICTORY comes up (`r13_victory`). The kill feed
    shows "ELIMINATED ENDER DRAGON". The pause menu reads "0.3.3 · ASSETS 0.3.3". Not judged: the two sounds'
    balance against each other (played at Overwatch's file levels).

### Build 0.3.2
Same asset pack as 0.3.1.
- **Movement feels like Overwatch's, not floaty (#31).** Research (tools/reference/movement.md) found the jump
  already right and everything around it slow or Minecraft's. Overwatch's own mover (each hero's CharacterMover in the
  game data, read offline; its numbers agree with the Workshop measurements) now drives hero mode, three steps a tick:
  - On the ground: friction 15/s on at least 4.5 m/s, acceleration 35 x the input speed. Full speed in one tick (was
    two), a stop in about two, a strafe reversed in one (was four: ADAD felt mushy).
  - In the air: 3.5 x the input speed (19 m/s² at a run, was 12). Input within 90° of the velocity turns it without
    slowing it (Geoff Goodman's 2018 description; a 90° turn takes 0.45 s), input against it brakes: holding back
    after take-off now turns the jump around before landing. Speed above the run speed (buffs included) decays by
    2/s in the air.
  - Falling follows the wiki's measured curve (v = 30 tanh(17.5 t / 30)): 15.8 m/s after 1 s (was 13.3); a 20-block
    drop lands in 1.63 s (was about 1.75).
  - The camera no longer bobs and rolls while running, and the view no longer widens with speed (Kitsune Rush zoomed
    it out 15%). Both only in hero mode; Minecraft mode keeps the player's View Bobbing and FOV Effects.
  - Played (harness keys through the keyboard handler, a per-tick `trace`, old build against new): from rest to 5.5
    in 1 tick (was 2); stop 3.0, 0.25, 0; ADAD reversal 1 tick each way (was 4); W then S after take-off reverses
    in the air (old: slowed 0.6 m/s a tick, never reversed); A instead of W after take-off turns 90° at 5.49-5.50 m/s,
    W+A turns 45° the same way; a standing jump then W reaches 5.5 in 0.3 s; jump apex still 0.98 m; falling 15.85
    m/s at 1 s (old 14.8 at 1 s from rest). The horizon stays on the same rows in six frames of a run (old: moved
    and tilted 1-4 px at 854x480: `r12_run_*`, `r12n_run_*`); in Kitsune Rush a house right of centre stays at 180 px
    from the centre (old: 148 px, `r12_fov_*`). The course: into a wall and along it (stops, slides at 5.3 m/s with
    W+D), the 1-block ledge (still lifted on), four oak stairs and a slab step at full speed, water and a ladder
    (Minecraft's own, unchanged), the wall climb (8.3 m/s for 10 ticks, over the top), crouch 3.0 m/s, a zombie's
    hits (20 to 15 health, knockback 4.4 m/s carried in the air, stopped in two ticks on landing), TNT throwing her
    at 10 m/s (decays to 5.7 over 1.6 s in the air), 7.15 m/s in Kitsune Rush, and Minecraft mode (G off: sprint 5.6
    m/s and the sprint-jump boost as before).
  - Not done: the 20 Hz tick's latency (the camera drawn a tick behind; an experiment for later) and crouch stopping
    at ledges like Minecraft's sneak. Not tried with a second player.
- Dev harness: `trace start` / `trace` (per tick: speeds, height, on ground) and `press <key> down|up` (hold a key
  through the keyboard handler).

### Build 0.3.1
Its asset pack must be rebuilt: Kiriko's model gains two clips (re-export her with `tools/owm_survey.py ... --glb
--keep=tools/clipmaps/kiriko.txt`, copy it to the pack as `hero_models/kiriko.glb`, then `zip`). An older pack still
works, with her plain standing pose on the select screen.
- **Hero select pose (#29):** Overwatch's own hero select animation, from her showcase entity in the game data:
  `B5DE`, the intro (2.43 s), plays once when the screen opens; then `B9E2`, the hold (3.87 s, only breathing), loops.
  Both are in `tools/clipmaps/kiriko.txt` as `select_intro` and `select_hold`.
- **She looks straight ahead on the select screen (#30):** not at the mouse, and not tilted by the player's pitch.
  - Played: opened hero select with H after respawning; screenshots at 0.3, 1.0, 1.8, 2.6, 4.0 and 6.0 s show the
    intro (kunai raised, hands together) then the hold (ofuda up by her face), with 2.6 s and 6.0 s the same pose
    (`r12_sel_*`). Closed and reopened: the intro plays again (`r12_reopen_0.3`). Through the pause menu's Change
    Hero: intro at 0.4 s, hold at 3.4 s (`r12_change_*`). In-game third person keeps her usual stance (`r12_3p`).
    The pause menu reads "0.3.1 · ASSETS 0.3.1", not flagged (`r12_pause`). Not tried: the select screen on a first
    join, and switching between two heroes (only Kiriko is playable yet).

### Build 0.3.0
Same asset pack as 0.2.0.
- **Hero mode by the G key alone (#26, the owner's call).** The hotbar no longer decides it: hero mode is a flag G
  switches, saved with the player through death and rejoining. Picking a hero turns it on. In hero mode the hotbar
  keys and scroll do nothing (there's no hotbar there), and the hero weapon item that held slot 1 is gone
  (removed from old inventories). CLAUDE.md's rule is updated.
  - Played: picked Kiriko (hero mode on, slot unchanged); G off and on with the real keys; key 4 in Minecraft mode
    (slot 4, still Minecraft mode); key 7 in hero mode (no change); death and respawn (still hero mode); no weapon
    item left in the inventory (`r10_pair`).
- **Kunai ammo returns at 65% of the reload (#28):** 0.845 s, Blizzard's patch note (May 9, 2023), not the wiki
  infobox's 0.65 s. A throw could cut the reload short 0.2 s too early. Played: a throw 0.7 s into the reload is
  refused, one at 1.0 s ends the reload's tail (Overwatch's animation cancel). Ofuda still interrupt the reload with
  "Healing Ofuda cancels reload" on (Overwatch's default).
- **On a server without Overcraft (#32):** no hero select on joining, no asset-pack message, and G/H do nothing (the
  rest was already off: such a server never sends a hero).
  - Played on a real vanilla 26.3 server (local, offline mode, flat; with build 0.3.3). The steps:
    - Joined: Minecraft's HUD and hand, no hero select, no Overcraft chat (`r14_vanilla_join`).
    - G and H: nothing happened (`r14_g`, `r14_h`). Esc opened Minecraft's own Game Menu (`r14_esc`). Chat was plain.
    - Sprint ran at 5.61 m/s with the 9.6 m/s sprint-jump, Minecraft's numbers.
    - A zombie took her from 20 to 16 health.
    - /kill: Minecraft's death screen; respawned with no hero select (`r14_respawned`).
    - Disconnected and rejoined: still plain (`r14_rejoin`).
    - Then the Overcraft world: hero select on joining, and G switched hero mode off and on.
    - Logs: the client logged nothing from Overcraft. The server logged no unknown-packet complaints and no kicks.
  - What still shows: Overcraft's key bindings in Minecraft's Controls screen (any client mod's do).
- **Suzu's ring (#22)** finds the ground up to 8 blocks below the burst (it was 2), for bursts on an ally in the air.

### Build 0.2.0
The first versioned build (#21). Everything before it in this log was 0.1.0. Its asset pack must be rebuilt
(`py tools/build_asset_pack.py sounds <extracted>`, then `zip`): an older pack is flagged in chat on joining, and in
the pause menu.
- **Versions (#21):**
  - The pause menu shows the build ("OVERCRAFT 0.2.0") and the asset pack's version, in red when the pack is older
    than the build needs (`Overcraft.ASSETS_NEEDED`).
  - `build_asset_pack.py zip` writes the build's version into the pack (`assets/overcraft/asset_pack.json`).
  - Joining with an old pack says so in chat.
- **Her own sounds in her head (#17):** Swift Step's sounds were still left behind (bound to her feet, they also came
  from a direction as she turned). Every sound she makes for herself now plays in her head, with no position, as
  Overwatch's own sounds do:
  - the cast, throws, reloads and hit confirmations;
  - her voice lines and quick melee;
  - the ult line and the climb.

  Others hear her voice lines following her. Her Swift Step line now plays once she has arrived, not at the key
  press.
  - Reproduced: the cast placed at her feet, `at 80.5 -61.0 80.5`.
  - Played: every own sound "in the head"; the line after the cast, once she was 12 m away.
- **Quick melee in first person every time (#24):** the server picks one of three melee clips; the first-person model
  has one. Two melees in three played nothing in first person (6 of 6 in the reproduction). A missing numbered
  variant now plays the plain clip.
- **Wall climb hover (#25):** in Creative, a double tap of jump while climbing switched on flight, and our movement
  under Minecraft's flight damping floated her at vertical speed 0, sinking 0.5 m/s. Hero mode now has no Creative
  flight; Minecraft mode keeps it.
- **Protection Suzu blocks knockback too (#27):** phased allies are out of explosions altogether, and take no
  knockback. A creeper's blast inside Suzu's 0.5 s: no damage, no movement; the same blast without Suzu moved her
  1.3 m.
- **`/overcraft reset [players]` and `/overcraft ult [players] [percent]` (#23):** operators only. They ready the
  cooldowns and refill the ammo, or set the ult charge.

**The owner's playtest, first batch** (issues #11-#20, from build b480e53; each reproduced in game first, then played
again on the fix):
- **#11, reload played the wrong animation** (quick melee in third person, an ofuda throw in first person). The clips
  we called the reload were a variant of the ofuda throw. Her real reload is a single clip (alias 0x004, which we had
  called "equip"): a fresh fan of three kunai, drawn and fanned (third person ABCF, 1.33 s; first person A810,
  1.47 s). Clip maps fixed, and the two models' clips renamed in place (`tools/rename_glb_clips.py`): **the asset zip
  needs rebuilding** (`py tools/build_asset_pack.py zip`). Played: R in both views (`r8a_rl1_sheet`, `r8a_rl3_sheet`).
- **#12, hold-mode ofuda looked like they all left at once on release.** Overwatch does refill the ofuda when you
  stop (the wiki: "automatically reload when they are not in use ... all 10 restored"). But ours played the wrong
  reload clip (#11), dimmed the whole counter, and blocked a new press until the refill. Now:
  - the counter keeps the ofuda left;
  - a new press throws them at once;
  - the refill has no animation of its own: the volley's end clip shows the new ofuda.

  Played: released at 6, pressed again (6 -> 2), refilled to 10 (`r8a_of_sheet`).
- **#14, first-person arms:**
  - 10% bigger on screen.
  - No Minecraft walking bob: it swung them like Steve's hand (`h14_sheet`). Also dropped: Overwatch's add_walk
    layer, played as raw deltas, which lifted them about 85 px while moving.
  - They now drift a little against the movement: 21 px aside strafing, 27 px up falling, within 3 px still while
    running (`r8a_*`).
- **#15, projectile sizes:**
  - Minecraft widens every projectile's hits from 0 to 0.3 m over its first 8 ticks, whatever its size. Ours now hit
    with their own radius from the first tick.
  - Kunai 0.195 m (base 0.12 plus Overwatch's 0.075 for projectiles over 50 m/s; the wiki: 0.19), ofuda 0.3, Suzu
    0.2. Played on a husk 6 m away: 0.15 m outside its box hits, 0.25 m misses.
  - The thrown ofuda's look is back to the effect data's 0.75 m.
- **#19, her eyes looked dead:**
  - Overwatch's eye-shadow shell (a flat near-black texture, faded by the game's shader) was drawn solid over her
    eyes. It's no longer drawn.
  - The eyeballs' images have only the iris opaque (the shader adds the white), so the eye white now goes in under
    them.
  - Select screen before/after: `eyes_pair2`.
- **#20, friendly fire:** a new option (Options > HERO > ALL HEROES, off by default). On, your kunai and quick melee
  hurt allies (players on your team, pets, villagers). Played: kunai at a villager off (20 -> 20) and on (20 ->
  10.4), quick melee on (10.4 -> 7.2).

**The owner's playtest, second batch:**
- **#18, Victory.** Killing the Ender Dragon shows Overwatch's VICTORY to everyone in the End: big gold letters over a
  dark band for 5.6 s, from the moment the dragon starts to die. The announcer's line and the music are sound events
  waiting for the pack (identified in `tools/reference/sounds-round8.md`, not mapped yet).
  - Found on the way: kunai went straight through the dragon. Its hitboxes are part entities, so the check for what
    a kunai can hurt refused them. A hit on a part now hurts the dragon through it, and the head counts as a crit.
  - Played: a dragon at 3 health killed with kunai (`vic_f_sheet`). Note: a NoAI dragon can't be hit by anything
    (it never places its parts).
- **#13, voice lines match what's happening:**
  - "Now I'm having fun" is a multikill line in the game data and on the wiki, not On Fire's. Multikill fired on any
    two kills of anything within 4 s, on every kill of a chain. Now it fires only on enemies (hostile mobs, enemy
    players), once per burst (the 2nd kill), at most every 15-20 s (the data's cooldown).
  - **On Fire** exists now. Points come from damage (100 per victim's full health) and healing (1 per 5 HP), decay
    5 a second, and catch fire at 250. These are the wiki's numbers; Blizzard never published OW2's. Blizzard's
    3 s wait before catching fire again is in too. On Fire plays its own lines ("I'm on fire") and sets the HUD
    portrait alight: an orange border, glow and flames (`r8x_fire_pair`).
  - **Hero-specific lines** only play for their hero: "Rolling with you" when Swift Stepping to Wrecking Ball,
    "Howdy" to Ashe or Cassidy, a Reaper healing line... (13 Swift Step heroes, 3 for healing), with Overwatch's
    weights. Headshot and in-air kills have their own elimination lines.
  - Skin and seasonal lines are out of the generic pools. Pools are no longer cut to 8 lines (the heal pool has 20),
    and each line keeps Overwatch's weight (sounds.json `weight`).
  - From `tools/reference/kiriko-voice.md`: criteria and weights read from the game data, offline.
  - Played:
    - three husks killed in a burst: the multikill line on the 2nd, nothing on the 3rd;
    - a cow: no line;
    - On Fire reached, with its line and the burning portrait.
- **#17, Swift Step's sound.**
  - The hand seal's whoosh (2.7 s) played at the spot she cast from. She teleported away and heard it fade behind
    her, then the arrival played where she landed.
  - Now her own sounds follow her (bound to her). She hears the whole whoosh and no arrival: the game plays her only
    the cast. Others hear the arrival out to Overwatch's 70 m.
  - Played: the harness's new `heard` command lists her client's sounds: the cast bound to her, then the voice line.
- **#16, Kitsune Rush's corridor sound.** Each player in the corridor hears it in their head:
  - the opening hits on entering, and three looping beds at the game's pitch (one 1.79x);
  - a 0.3 s fade-in, and a 2.5 s fade-out after leaving;
  - entering again starts it over.

  Played: in, out (silent about 3 s later), back in (the start plays again).
- The asset zip needs rebuilding for all of this (`py tools/build_asset_pack.py sounds <extracted>` then `zip`).

**Seventh critique round** (`tools/reference/critique-2026-10-26-round7.md`). Each item was reproduced on the old build
at 1080p, then fixed and played again:
- **Kitsune Rush in first person no longer turns the view mint.** The cast's smoke cloud spawned around her own camera.
  Her own view now gets a small cyan burst between the palms; others still see the smoke at her hands. Under the hands
  the grass keeps its colour (87°, it was 128°).
- **No glow ball in the gates.** Each gate's rising flash hung in it like a sun, brighter than the fox. Without it the
  fox showed matte blue: its body was drawn over its own glow. It is now all added light, glowing white-cyan, brighter
  than the sky.
- **Colours over grass:**
  - The unaimed talisman pair is blended, teal in flight (166°; it read pale green, 119°).
  - The rush's "+" sparkles are blended gold (52-58°; they were lime, 71-74°).
  - The path tiles are bluer (170-181°).
  - Faint gold is brighter and more orange.
- **Protection Suzu's 5 s ring lies on the ground.** It is laid in short pieces, each on the surface under it, over
  slopes, steps and leaves. Before, one flat circle hung in the air through the trees (`r7l_suzu_*`, `r7n_suzu_*`).
- **The ofuda throw's golden puff follows the flicking fingertip** in first person. Before, it stayed at a world point
  right of centre while the hand moved on.
- **Swift Step's LSHIFT box turns coral from the key press**, through the hand seal, as in Overwatch. Its screen flash
  now comes with the step, not the press.
- **Ally health bars:**
  - Lost health shows as separate empty slots, no longer one dark slab.
  - A bar that would cross a screen side is hidden, as one off the top already was.
- **HUD portrait:**
  - The frame is Overwatch's tall hexagon (a gabled top, the point below), with her hair and the mask's ears over its
    top edges.
  - The party box is 30 x 44 with a thin pale digit.
- **Kitsune Rush at night:** the edge mist is cyan (185-190°), no longer grey fog.
- **Left as is:** the held talisman's grey back is Blizzard's baked texture, on a separate layer of the paper.
- **The owner's call:** Minecraft's blob shadow (both in HANDOFF's questions).
- **Harness:** `state` reports the first-person fingertip (`fingertip`).

**Minecraft's other body poses on her model** (found playing; the hero renderer drew her upright through all of them):
- **Crawling** under a one-high gap: she stood in it, the camera inside her legs (`ps1_sheet`); now prone, along her
  box (`ps2_crawl`).
- **Sprint-swimming** (Minecraft mode): now horizontal, swimming away (`sw2_sheet`); hero mode has no sprint, so she
  wades upright, as in Overwatch.
- **Elytra gliding**, in both modes: now pitched into the glide, head first (`gl3_sheet`).
- **Riding** a boat or a horse: crouched (Overwatch has no sitting clip; crouched is the nearest).
- The pitch and offsets are Minecraft's own (AvatarRenderer.setupRotations), her legs straightened as in bed.
- **A ridden animal's hearts** sat on the ability boxes in hero mode: they now sit above the health readout, where
  the air bubbles go (`ps2_sheet`).

**Fixed: asleep in a bed she stood upright on it** (found playing a night in survival). The hero renderer drew her
at her yaw like any other moment; Minecraft lays a sleeping player flat. She now lies on her back, head on the pillow,
along the bed's direction (Minecraft's offset), her legs and hips straightened (her idle stance's tilted hips and bent
leg pointed one leg at the sky, `sl2_sheet`), no aim lean or head turn. Played: F on a bed in hero mode, north- and
east-facing beds, front and back views (`sl3_sheet`, `sl3z`); the first tries: upright (`bedp_z`), legs up (`sl2z`).

**Fixed: status-effect icons covered the kill feed** (found playing: a weakness icon hid a line's victim). The feed
already moved below Minecraft's toasts; it now also starts below the effect icons' rows (one row for benefits, two
with a harmful one). Played: a kill with no effects, with Speed, with Speed and Weakness (`kf_effects`). Also seen:
the dismount hint names the hero crouch key while riding a horse in hero mode, and drowning works as in Minecraft.

**Underwater, the air bubbles join the hero HUD** (found playing in a lake): Minecraft's bubbles drew in their own
place, against the ult meter and the ability boxes. In hero mode they sit just above the health readout, as wide as
its pips and tilted with them (`air2`: full, then draining); Minecraft mode keeps vanilla's. The first try overlapped
the health number (`air`). Also played in water: she floats in her fall pose, the HUD and arms as usual (`sw_sheet`).
Checked: every other screen shape still fits (21:9, 4:3, 5:4: `asp2`); the model costs about 3 ms a frame in third
person in the forest world, 1 ms in first person; Kiriko's numbers match the wiki's patch log (its ability box is stale
on three of them: seek range, fire rate, kunai size).

**Fixed: "ELIMINATED <name>" could stay on screen for good** (found in the play pass: "ELIMINATED PIG" over every
frame in the survival world, minutes after a kill in the test world). The caption and the hit marker time themselves
on the world's clock; a kill in an older world, read in a younger one, had a negative age, clamped to "just now".
They're cleared on leaving a world, and an age well below zero reads as long past. Reproduced (`elim_now_c`); after:
the caption at the kill, gone 2.5 s later, nothing in the next world (`el_fix`).

**Fixed: Swift Step could put her inside blocks** (found in the full play pass below: the tamed wolf was in a hill,
and she landed in it, suffocating, 250 to 238). With no room beside the ally it fell back to the ally's own spot,
which fits a wolf but not her. Now: beside, either side, the near side, on them, on top of them, and if she fits
nowhere, no step (the "denied" click, no cooldown spent). Reproduced first on the old build: a wolf in a one-high
tunnel, she landed in the stone (`tun_after`). After: one-high tunnel, she stays, cooldown 0 (`tun1_aim_c`: the
target was found); two-high tunnel, she lands just in front of it (x -13.4, the wolf at -14.5).

**Played: a full pass on a fresh normal-terrain survival world** (CLAUDE.md's pre-release play; harness `newworld
<name> normal`): Kiriko picked on join with real clicks on the select screen; Minecraft mode: punched a log out by
hand (0 to 1), crafted 4 planks in the inventory grid by clicking, tamed a wolf with bones; night on Normal with
natural spawns (12 hostiles within 64 blocks, the forest kept them back; kunai at range took them from 7 to 2); a
zombie killed her (3 per hit, natural regeneration between), death screen, respawn with the kit and ult kept; Save
and Leave, rejoin: hero select, Enter kept Kiriko, ult kept (`pp_*`, `ppn2_sheet`, `pp_death_sheet`).

**Fixed: her leg kicked out for a moment every 3 seconds, again** (round 6 #3, a Swift Step arrival caught it).
Overwatch's breath clip has two broken right-thigh keys; the load-time mend caught the one at 0.167 s but not the one
at 1.967 s, whose neighbours are 23 degrees apart (the mend wanted under 22.5). Now it takes neighbours within 45.
Reproduced first: idle, the game frozen and stepped a tick at a time through a breath cycle: one tick in 64 with the
leg kicked up (`br_sheet`, `kick_repro`). After: 66 ticks, none (`bf_sheet`).

**Round 6 of the critique** (`tools/reference/critique-2026-10-26-round6.md`), played after each:
- **The "wings" on homing ofuda** were the next pair just thrown (toggle throws the whole clip): each 0.75 m talisman
  a metre from the camera filled the sides of the view. Talismans are 0.5 m and fade in from 2.5 m; their ribbons
  start on them, about 0.7 m long and 5 cm wide, and fade in from 2.5 m too (`of2_sheet`, `of2az`).
- **Teal over grass read mint, gold olive**: the faint teal effects (ofuda trails and flowers, healing glows, Swift
  Step rings, petals and puff, the rush's smoke, rings, tiles and speed lines, the fox's wake) are blended in a
  blue-leaning teal instead of added; blended gold more orange (`of2cz`, `fx15_sheet`).
- **The fox**: no separate glow ball over it; its own glow stronger, so the body is the bright thing (`fx15_fp_b`).
- **The first gate in first person**: gates are gone within 3 m and full from 8 m.
- **The rush view's mist** tinted the whole screen mint: lighter. The cast's smoke fainter.
- **Chat behind the death screen** was Minecraft's, crossing the portrait: it's hero chat there too (`dchat`).
- **An enemy's effects**: tiles and petals red, not brick brown; gates stronger; the fox red, not lilac-grey (with a
  second client on another team, `en6_sheet`).
- **Minecraft mode's glove** is red with black knuckle pads, as hers (`glove2z`).
- **The ofuda throw's puff** is shorter (it stayed in the world after the hand moved on).
- Not changed: the kunai glyph and in-flight look, the first-person paper in the flicking hand (Blizzard's), chat's
  typing look (Minecraft's while typing, so clicks land).

**The HUD portrait like Overwatch's** (round 1 #27 and #28, open since): the frame ends in a point, and the portrait is
Overwatch's own HUD head art (the pack's `head.png`) with her ponytail breaking out over the frame's top, drawn over
the border (it was the square portrait clipped inside); the Esc menu's portrait too. Left of the name, a tall
light-blue "1" box (Overwatch's party slot, #41CCFD) with the underline running from it. Played: `pf_cmp` (against
`ref_queued_02`), `pf_menu2c`. (The wings and level badge round Overwatch's are rank cosmetics: not ours.)

Also played: changing hero with H (a bed that isn't her spawn: "Go back to your bed"; the Esc menu's CHANGE HERO
greyed; made her spawn: hero select opens, "near your bed", Esc keeps Kiriko: `hs_sheet`, `hs_bed2`). Suzu's cleanse on fresh frames (round 4 couldn't judge it: its captures predated the fix): Suzu at her
feet, her first-person arms flash white and her body glows white in third person, fading (`cg2_sheet`); low-health
edges at 50 of 250. Wall climb in first and third person (`climb_sheet`: her hands reach up the wall in turn, over the top
into idle) and quick melee on a husk (two punches, 20 to 13.7 health: Overwatch's 40 each, `melee_sheet`).

**Played: plain Minecraft in Minecraft mode** (survival, Easy; CLAUDE.md's slots 2-9 check after tonight's mixins on
chat, the HUD, the hands and the death screen): mined stone with a pickaxe (cobblestone 0 to 1), placed planks (8 to
7), opened a chest, the inventory (its preview shows Kiriko) and a crafting table, ate bread when hungry (food 0 to 5,
bread 4 to 3), G back to hero mode (`mcp4_*`, `mcp5_*`). Nothing broken; the misses on the way were the test's own
aim (`execute facing` aims from the feet unless anchored at the eyes).

**Ribbons no longer end in the ground in straight lines** (round 5 #4): a projectile's last position is inside what it
hit, and the ribbon's end there was cut off by the surface. Trails skip points inside solid blocks. Played: unaimed
ofuda thrown at the grass, frozen at three moments (`rib_sheet`, `rib3z`: soft impacts, no edges).

**Swift Step lands beside the ally** (owner: "Swift step should put you beside, yes"; the wiki: "at their side"). She
landed between the ally and where she came from, facing them, so they filled her screen. Now she lands shoulder to
shoulder: at the ally's side across the line she came along, her right first, then her left, then (no room either
side) the side she came from. Played (villager 10 m ahead, Swift Step): x 39.4 beside the villager's 40.5, same z, the
view ahead clear (`ss_beside_sheet`); a wall on the right: x 41.6, the left; walls on both sides: z 11.4, the near
side. With a second client: onto a player, x 39.4 beside their 40.5, neither view blocked (`mpss_sheet`).

**Minecraft mode's first-person arm is Kiriko's** (owner: "Let me see what first person kiri in minecraft mode would
look like"). With a hero picked her body is Kiriko in third person, but first person showed her own skin's arm. The
arm now wears a generated Kiriko skin (HeroArmSkin: her red sleeve and raised cuff, black wristband, dark fingerless
glove with red trim, skin fingers), painted row by row so it fits wide and slim arms, at four times Minecraft's
resolution, sharp like a skin. Held items draw as Minecraft's. Played: empty hand idle, punching, looking down, at
night, and G back to hero mode (`mcarm_compare`, `mcarm2_z`). A first try was soft-filtered and striped (`mcarm_z`).

**Kill feed rows closer to Overwatch's, and "ELIMINATED" on a final blow** (round 5 #10, #12). Portraits are 52 px
wide face crops of the hero art (were 34 px squares), with a bright 4 px edge on their inner end next to the middle
(#30B1DD ally, #AA3F66 enemy); names have no shadow (`feed3`). A final blow shows "ELIMINATED <name>" under the ofuda
counter for 1.6 s, the name in red (its size and place are ours: no reference frame shows one). Played: a kunai kill
on a husk (`elim2`; a zombie burned in the daylight first, so no caption: correct, the kill wasn't ours).

**Thrown ofuda are glowing talismans, gold or blue** (owner, this morning: "Two talismans do get thrown with each
burst. But they arent standing straight up like that. There is a different model; a glowing gold type thing for thrown
ofuda, or blue when it isnt tracking"). The effects survey agrees: in flight an ofuda is effect 2F93 (no target) or 7E2D
(locked on), a glowing talisman silhouette fluttering through four frames (mask 3A1EE, now in the pack as
`talisman_flight`), with a ribbon and a glow. Each ofuda draws that silhouette along its flight, head leading, added
teal or blended gold (and the enemy red); no model. Played (`pj2_sheet`): two gold talismans curving onto a villager,
two blue ones unaimed.

**Projectile models never drew** (found chasing round 5's "no paper on the ofuda"): the hero renderer hides props
parked within 0.3 m of a model's origin, and a projectile's model is small and centred there, so every triangle was
skipped: the kunai and the Suzu bell flew as glows alone. Projectile models now skip that rule (the bell shows in
flight, `pj2_suzu`). On the way: a card billboard for the ofuda's paper (first two tries in `pj1_sheet`, the paper pair
from her hand standing upright) was wrong, per the owner, and is gone.

**More of round 5:**
- Teal read mint over grass (hues 135-162 degrees against Kiriko's 176): the faint ends of the teal and cyan ramps move
  toward blue, the petals' tint too; the rush's path tiles no longer clip to flat cyan (`fx13_sheet`).
- The fox was a small dim figure in a 2 m mint glow ball with its wake seen end-on as a white ellipse: its glow is
  1.1 m and fainter, its wake low on the ground, its body brighter (`fx13_fp_a`: the fox reads).
- The first gate framed the caster's first-person view like a glass doorframe: gates are gone within 2 m of the camera
  and full from 6 m (`fx13_fp_a/b`).
- The ofuda ribbon starts behind the projectile, not on it.
- Not changed: the Swift Step seal and the kunai throw's hand (Blizzard's own first-person clips; the differences
  are in which moment was captured, and need frame-matched Overwatch footage), the kill feed portraits and an
  "ELIMINATED" caption (next).

**An enemy Kiriko's effects are red** (HANDOFF's "enemy-red view", Overwatch's rule: you see an enemy's effects in the
enemy colour). Only with scoreboard teams (players are allies otherwise). The server marks each effect for each player
who gets it (`EffectPayload.enemy`: the hero who made it is on another team); flights (ofuda, kunai, Suzu, the fox and
its petals and wake) check the projectile's or fox's owner on the client (the fox now carries its owner). Enemy effects
are blended, in a red picked on screen: added, the game's red ramp washed out pink-white over sky and grass (first try,
`en_sheet`). Played with two clients on two teams, the second watching (`en2_sheet`: Suzu's ring, the ofuda puff, the
Swift Step ring in red; `en3_sheet`: an enemy's rush, red talisman tiles, petals and sparkles, faint red gates, while
her own view stays cyan). Harness: `fx <effect> [variant] enemy`.

**Round 5 of the critique** (`tools/reference/critique-2026-10-26-round5.md`), first four:
- The ally bar sat on a close ally's forehead (anchored at the box's top centre, behind the face): it now sits above
  the highest of the box's top corners on screen (`r5_st`).
- A kunai's glint spawned half a metre from the camera stretched over the screen as a faint band, outliving the hit
  (`hm6_head`): no glints within 3 m of the camera (`hm7_head`).
- Suzu's 5 s ground ring was pale khaki; it's blended in a gold picked on screen (#FFD732) (`r5_suzu`).
- Swift Step's arrival rings were crisp neon hoops: fainter, fading as they open.

**Dying in hero mode keeps the hero's screen** (found playing a night raid: about 19 zombies from natural spawns
swarmed her in three rounds). Hero mode required being alive, so at death the HUD flipped to Minecraft's hotbar and
empty hearts behind "You Died!", and her arms to Minecraft's blocky arm. The HUD and the view model now follow the
hero and slot 1 alone (input still needs her alive): the death screen shows her HUD and arms (`death2_sheet`); dying in
Minecraft mode still shows Minecraft's (`death_sheet`, right). Also played around tonight's toggle default: G, a slot
change or a death mid-volley each end the volley, and it doesn't resume.

**Hero-mode chat in the HUD's sans, and out of the health's way while typing** (round 4 #12, and a bug found doing
it). Not typing: chat lines in Futura at Minecraft's capital height (a new `hud_chat` face; letters it lacks, such as
Japanese, fall back to Minecraft's font), starting 52 px in, without Minecraft's message-tag bar (`chat1c`, `chat2c`).
Typing: Minecraft draws chat from the chat screen, not the HUD, so the hero-mode lift never applied and the bottom
lines covered the health number (`chat3c`); it's now lifted inside the chat component, which also moves the clicks:
a suggest-command link clicked on its lifted line filled the input (`chat4c`, `chat5c`).

**The cooldown splash is a brush stroke round the digits** (round 4 #14): the digits' own shape grown 3-7 px in black
with a ragged edge and two short drips, instead of one round blot behind any number (`br2_all`: ours beside
Overwatch's "12").

**The saved ult charge also survives a death before a crash**: ult 70%, Save and Leave, rejoin, die, `/save-all`, kill
the game: on the next start 1957 (the 1911 saved, plus the passive charge).

**Round 4 of the critique** (`tools/reference/critique-2026-10-26-round4.md`, a sub-agent on fresh captures; its Status
section says what's done). Played in game after each change, before and after:
- **Ofuda hitting the ground or a wall**: the glow sank half into the surface and ended in a straight line, clipped to
  flat cyan (reproduced on a wall: cut on a diagonal). It's lifted off the surface just enough for the view angle, and
  blended (`fx9_ofuda_d`: soft, no edge).
- **Homing ofuda were cream comets**: blended gold took the game ramp's top, near-white. A gold picked on screen
  (#DCB900 to #A18700, the critique's samples) and the glow put behind the paper (`fx9_ofuda_b`: gold trails).
- **Kunai hits drew a teal bubble**: the in-flight lens glint, spawned while the client's kunai rested at the wall a
  tick before removal, its faint halo turned into a disc by gamma. Glints now only in flight, the halo cut: a hit is
  sparks (`fx9_kunai_a`; at night `hm6_head`).
- **Arms nearly black at night**: the view model now has a light floor (`hm6_sheet`: before left, after right).
- **Kitsune Rush gates**: white-cyan, faint where they face you and cyan at their edges, gone within 1.5 m and full
  at 4 m (a post a metre away was a slab of cyan); the "+" sparkles are soft glowing crosses that twinkle; the cast's
  smoke fainter. Also found playing: at the cast a 4.6 m flash two metres away covered the whole view in cyan; big
  sprites now fade over a reach scaled to their size (`fx11_sheet` before, `fx12_sheet` after).
- **Swift Step**: the slash arcs aren't drawn round her own camera (they swept over the crosshair; the screen's
  streaks do that job); the arrival's camera-facing ring (a bubble) is gone, its flash 0.8 m (`st_sheet`, `fx10_*`).
- **Ally health bar**: it floated 0.35 m above the head, near the top of the screen for an ally close by; it now sits
  a few pixels above the head (`st_c`). Pips 9 x 8 at an 11 px pitch (were 6 x 10 at 8).
- **Ofuda counter tiles** 30 x 15 px, overlapping like Overwatch's (were 25 x 14 with gaps).
- **Kill feed**: always a glyph (the weapon's art, else a fist for melee, a skull for the world's doing), a bold ">",
  and faces for mobs (read off Minecraft's own textures: zombie, skeleton, creeper, spider, villager, pig and 20 more)
  and for players without a hero (their skin). Played: a kunai kill on a zombie, a melee kill on a pig, killed by a
  zombie, killed by the void (`feed1_all`, `feed2_cz`); with a second client, a hero-less player killed by a zombie,
  seen by Kiriko with their skin's face (`mpf_kz`). (The feed is part of the hero HUD: hero-less players and
  Minecraft mode don't show it.)
- Not reproduced: a grey blade at the left edge during the rush cast (six cast frames). Open: the kunai throw's
  hand over the crosshair, the chat font, the cooldown splash's shape.

**The ult's charge survives leaving the world** (found playing: rejoining kept the hero but lost a 52% ult). Saved
with the player when they leave. Played: 60% (1638), Save and Leave, rejoin: 1680 with the passive charge, the HUD
says 61 (`ult_rejoin`).

**Kiriko's hero options** (Overwatch's "Hero-specific options", wiki table, with Overwatch's defaults): a HERO tab on
the Overwatch options screen (Esc in hero mode, OPTIONS). Healing Ofuda sensitivity and Swift Step sensitivity (10-100%,
narrow the lock-on cones), Toggle Healing Ofuda (**on by default, as in Overwatch: one press of the ofuda button throws
until the clip is empty or you press again**; off, it throws while held), Automatically climb walls (off), Healing
Ofuda cancels reload (on), Healing Ofuda UI (the counter under the crosshair, on). Hovering a row says what it does;
RESTORE DEFAULTS resets the page. Saved in `config/overcraft-hero-options.json`; the server gets the three it acts on.
Played through the harness (`opt_hero_s`, `opt_r4c`, `opt_hov1c`):
- Toggle: one press emptied the clip (10, 4, 0, then the refill to 10); press-press stopped at 6.
- Ofuda sensitivity, a hurt villager (10 HP) 12 m away, looking 5 degrees off it: 100% healed it to 19.6, 10% missed
  (10.0); 10% aimed straight at it healed it.
- Swift Step sensitivity 12 degrees off: the target diamond at 100% (`ss100c`), none at 10% (`ss10c`).
- Auto climb at a 13-block wall, forward held and one 0.1 s jump: on, climbed to the top; off, a plain jump.
- Cancels reload, three kunai thrown, reload, ofuda 0.2 s later: on, the reload stopped (kunai stay 12) and the ofuda
  threw at once; off, the ofuda waited until the kunai were back (15), then threw.
- Ofuda UI off: no counter under the crosshair (`opt_hudz`). Restore defaults: the file back to the defaults.
Harness: `hover x y` moves the game's cursor only (hover states, without the real mouse).

**The real Suzu burst and Kiriko's own kunai impacts** (the sound research's biggest gaps). A sound sub-agent extracted
the banks the first extraction missed, from the archived build, offline and read-only, with DataTool's own conversion
(`tools/reference/kiriko-sounds-extra.md`; the files stay in the archive's `ExtraSounds\`): 236 files. Now in the
pack: the Suzu burst's own sound (bank 76FD/96F8, 5 variants; it was a stopgap from a souvenir clip), the kunai's own
hit on a body (bank 8DE7, three layers mixed; it was a generic flesh hit) and on terrain (826E; it was a Minecraft
stand-in). Played with subtitles on (`snd2_sheet`, `snd3s_block`): "Kunai hits", "Kunai strikes" on a wall, "Suzu
rings"; `soundinfo` shows each event backed by the pack. Not used yet: the ofuda heal-hit banks (the current heal mapping
is medium confidence, the new ones unheard), the probable kunai whiz-by and fox footsteps (labels still guesses).

**Fixed: Kitsune Rush washed her whole view cyan at the cast** (found looking at fresh first-person captures, after
the fox got its glow tonight). The fox starts inside Kiriko, so its 2 m glow sat on the camera. The fox fades out within
4.5 m of the camera and its glow and wake start once it's past that; in front view it no longer passes through the
camera as a white shape either. Played: the cast in first person (`fox3_sheet` before, `fox4_sheet` after: the fox seen
running out ahead).

**Hit markers** (missing: no capture had shown a hit). Every kunai and quick melee that deals damage flashes Overwatch's
X of four strokes round the crosshair for 0.2 s: white on a hit, red on a critical hit, larger and red for 0.45 s on a
kill. The server tells only the attacker (`Effects.hitMarker`). Shapes and colours are ours, after the game's; no
reference measures them. On the game clock, so they pause with the game. Played frozen 0.15-0.2 s after each throw
(`hm4_sheet`, `hm5z_kill`): body, head, kill.

**Low-health edges from 30%**, the wiki's number ("~25-30% or lower ... blood appears around the borders of the
screen"); it was 35% (ours).

**Played: other screen shapes** (`asp_w`, `asp_pair`): 21:9, 4:3 and 5:4 with the new HUD; nothing overlaps.

**Played: a night fight on Normal** (CLAUDE.md: "a real fight"): three skeletons and three zombies against Kiriko in
open ground, the harness aiming kunai at the nearest of each, Suzu, ofuda at her feet, a strafe-jump, the ult. She dies
in the fourth round both times (250 to 0 in about 6 s once both groups reach her; her ult charge climbs from her hits
throughout, so the kit works). Six mobs at once is a lot for a support with scripted aim; no bug found. (`fg1_sheet`.)

**Her model draws faster** (performance). Found by playing: third person ran at 31 FPS against 115 in Minecraft mode
(this machine's dev client runs on its integrated GPU). Measured with new harness timers (`timing`, `timing stride N`,
`timing cull on|off`, `state` now has `fps`): posing her took 0.6 ms a frame and writing her vertices 5-6 ms; the rest
of the 23 ms was moving her 67,500 triangles to the GPU, and frame time scaled with the triangle count (all 31 FPS, half
62, a quarter 83, none 115).
- Triangles facing away from the camera on her nearly closed pieces (the body: under 3% of their edges open) aren't
  sent: they're hidden behind the piece's near side. Open pieces (hair and cloth cards, paper) show both sides and are
  sent whole. A first version culled everything, believing Minecraft's cutout entity pipeline culls; it doesn't, and
  her hair showed the sky through it from below (`caw`: caught comparing culling on and off from four angles).
- Each vertex is put in the camera's space once, not through two allocating calls.
- Drawn as triangles through a copy of Minecraft's cutout entity pipeline (`FxRender.heroCutout`), not as quads with a
  corner doubled: a quarter fewer vertices to send.
- Third person 31 -> 50 FPS, first person 70 -> 99. Not on the select screen (Minecraft's GUI view of a model has
  no camera at the origin). Checked: the same pictures with culling on and off, from four angles and close on her head
  (`ca_sheet`, `caw2`), first person and the select screen.

**Kiriko speaks for the game's moments** (issue #5): her own recorded lines from the archive's voice categories, the
unconditional ones (lines whose criteria name a hero or map are left out; "NOT (scripted event)" is the normal case),
English first, up to 8 a moment (`tools/soundmaps/kiriko.txt`, picked by a script):
- "My ultimate is ready" the moment the ult fills; a shout on every quick melee; a remark after a melee kill, a taunt
  after other kills (by chance, spaced out), "Fox in a hen house" on a second kill within 4 s; a respawn line ("Let's
  get back to it") most respawns; "I'll find my own path" on picking her.
- Her hurt and death sounds are her own grunts and dying cry instead of Steve's (a Player mixin, on every side; burning,
  drowning and freezing keep Minecraft's), so they show as "Kiriko grunts", "Kiriko cries out".
- Healing lines now and then ("Be healed", "Like a gentle rain": the sound research's 0.15 chance per heal, at most one
  every 20 s, ours). The heal event existed but was never played.
- Played with subtitles on (`vo1_sheet`, `vo2_sheet`, `vo3s`): melee, ult ready, a kill, hurt, three deaths and
  respawns, healing a hurt villager ("Kiriko: Healing" on the first volley).

**Fixed: the ult's charge was lost on death.** Overwatch keeps it. Reproduced: 1638 points (60%) before dying, 11
after respawning; now the same before and after (2725 and 2725).

**Played: the coat from the side** (R2 #19 said "rigid boards to the ankles"): a second player watching her run past
from 5 m, the coat splits at her legs and trails behind as she runs, hanging when she stops (`cs2_sheet`, `cs2z`).
Left as is.

**Hero-mode chat is bare text** (round 3's #12): no dark panel behind the lines while nobody's typing, as
Overwatch's; the panel comes back while typing, and Minecraft mode keeps its usual chat (`chat_sheet`). Also seen:
Suzu's dome is there (an 8 m hemisphere for 0.3 s), but thrown at her own feet she's inside it and it reads as a
cyan wash over the whole view (`dome_sheet`).

**The critique's third round** (`tools/reference/critique-2026-10-26-round3.md`: 15 items on the newest captures).
- The volley bar's tiles are rounded rectangles about 25 x 14 px with their long sides rising 40 degrees, as measured at
  12x on Overwatch's frame (the earlier flat-topped shape read as hazard stripes, #7).
- Cooling down, the ability icon is a faint ghost behind the splash, not black (#8). Health number 8% smaller (#13);
  panel lines a 4 px core with a darker halo (#14); kunai ammo ends at x 1836 (#15).
- Low health darkens the corners and lays crimson smoke over them, deep in the corners (about 450 x 280 px), so it
  stays red over the sky (#3). Swift Step's flash is dark mottled teal smoke in the corners (#2).
- The kill feed in Overwatch's colours (teal-blue, crimson), portraits on the inside next to the weapon, always a thin
  ">" after it, a light inner edge on each name box (#6). Played: a player kill (`r3d_feedz`).
- Gold ofuda blended strongly enough to stay gold over grass (they mixed to khaki, #4); teal ofuda with a fainter trail
  and glow so the paper reads (#9).
- Kitsune Rush's cast: a few small rings, no 3 m ring round her (a bubble again, #5). The gates' "+" sparkles smaller
  and dimmer (big white crosses up close).
- The fox is a spirit: its texture at 60% opacity, full bright, with a cyan glow over it (#1: it read as a plush toy).
- Suzu's cleanse keeps her shape: a softer overlay and glow, in third and first person (#10: a flat white cut-out).
- Played (`r3_sheet_a/b`, `r3b_sheet`, `r3b_vol`, `r3b_cd`), and the first-person wall climb (`cl2_sheet`: Blizzard's
  hand-over-hand clip plays; round 2 hadn't been able to check it).

**Kitsune Rush's path laid with Kiriko's own talismans** (round 2's #17: "blank glass tiles"). The tiles are now her
paper talisman, its seal and glyphs glowing teal: cut at load from the ofuda model's texture in the local pack
(`EffectArt.keepTalisman`; plain cards without the pack). The torii gates fade in over their bottom 0.6 m: their posts
are open tubes, and their ends showed as rings on the ground. Played: the rush in first person, level and looking down
(`tal_sheet`, `tal2_z`).

**The ofuda flick no longer shows the redraw fist mid-volley** (round 2's #20). The throw clip (B0E1) is the flick,
then a fist drawing a fresh fan from the belt; while fire is held only the flick repeats now, the redraw plays when she
stops. Checked with the harness's new `anim1p` (the first-person action step) while holding fire: the 10 ofuda go in
about 0.7 s, mostly during the 0.2 s start clip (B1D6: from the idle fan pose out to the flick), then the reload; the
critique's "hand at the left edge holding the fan" frames are those two of Blizzard's clips, kept (`ofj_sheet`).

**Played: water, a ladder, a boat in hero mode** (CLAUDE.md's untried cases; `env1_sheet`). In a 3-deep pool she
treads water (the fall pose) and gets out with jump and forward; up a ladder 4.4 m in 2 s; F gets her into a boat,
crouch (LCtrl) gets her out. Fixed: the boat said "Press Left Shift to dismount", and in hero mode Left Shift is Swift
Step; it now names the hero's crouch key ("Press Left Control to dismount"), Minecraft mode keeps Left Shift
(`boat2_sheet`). The Nether (`nether_sheet`): hero mode and the HUD work there; set on fire, she burned (the flames
over the view), and Suzu at her feet put it out (Fire back to -20 ticks) and healed her to 250.

**Played: the hero's life cycle** (CLAUDE.md's general play, the parts not covered above; `lf1_sheet`, `lf1_sheet2`).
H 80 blocks from any bed: "Go back to your bed to change heroes", no screen. H beside a bed set as spawn: the select
screen ("near your bed: pick a new hero"), Enter keeps Kiriko in hero mode. Esc: the Overwatch menu (sub-role shown);
Save and Leave goes to the title screen; reopening the world shows the select screen with Kiriko already picked, Enter
puts her back in hero mode with her HUD.

**Allies feel Kitsune Rush on their own screen** (round 2's #17, in part: the ally "sees nothing"). The rush's
in-path mist and streaks are their own HUD element, shown to any player the rush is speeding up (the server's speed
lines on an ally name them), not only to heroes. Found on the way: a player without a hero had no HUD masks made, so the
first try drew Minecraft's magenta missing texture (`rv_sheet`); made on demand now. Played with two clients
(`rv2_sheet`: the second player, no hero, standing in the path).

**Suzu's cleanse glows white** (round 2's #18: the overlay alone only paled her, "a ghost"). Hero models are drawn a
second time as pure white-cyan light while cleansed, fading over 0.65 s (`HeroModelRenderer.submitGlow`); mobs keep
Minecraft's white overlay. Played: Suzu at her feet from the front (`cg_sheet`: a solid glowing silhouette, then
fading) and in first person (`cg_1pz`: her arm glows). The paleness the critique saw a moment later is the burst's
dome lighting the whole view (the sky too), gone within 0.4 s.

**The ofuda read as paper in flight** (both critiques' #2). The projectile is a flat sheet, and the renderer laid it
along its flight with its face level: edge-on to the thrower, so only the trail and glow showed. Now it turns its face
to whoever watches about its line of flight, drawn twice its model's size (ours, about 0.36 m), with a thin ribbon
(7 cm) and a small glow. Played: talismans summoned standing still, then throws at the ground and onto a villager
(`pq_sheet`, `pr_2z`: pale cards with a light teal glow; before, cyan comets in halos).

**Her leg no longer kicks out at idle** (a bug the critiques saw three times: "a leg up to shoulder height" in the
Suzu throw, "one leg sticks straight out sideways" at the Swift Step arrival, and once in a frozen reload frame). Not
the throws: Overwatch's standing breath (AFDB, as exported) has two broken keys on the right thigh, each turned 180
degrees for one frame, so every 3 seconds at idle the leg flung up for about 60 ms, whatever else was playing.
Reproduced: 40 idle screenshots 0.08 s apart on the old build, frame 16 has the leg straight up beside her head
(`br_before`). Fix: clips are mended at load, a rotation key turned over 90 degrees from both neighbours that agree
with each other takes their average (`SkinnedModel.dropRotationSpikes`). After: 80 frames over two loops, no kick
(`br_after`); the ult cast no longer kicks either.

**The critique's second round** (`tools/reference/critique-2026-10-26-round2.md`: a fresh critique sub-agent's 27
items on the new captures, measured against the same Overwatch frames).
- HUD: the volley bar's segments are fat tiles again, as on Overwatch's frames (they had become thin slashes, #3); the
  ult meter at rest is see-through, only its tick band darkened, no unfilled ticks (#10); the ready halo wider (#26);
  weapon panels as tall as Overwatch's (lines 61-62 px apart), 16 px between them, mice raised, ammo text 16 px (#11,
  #15); lines with a soft falloff; ability boxes, underlines and pips drawn as single smooth quads (they stepped in
  1 px slices where the HUD slopes, #21).
- Chat in hero mode is Overwatch's size and place: small text at the left above the health, its bottom near y 700
  (#9); while typing it stays full size.
- Low health: mottled red edges, deepest in the corners and about 150 px deep, red over the sky (#12).
- Swift Step's first-person flash: teal only at the edges with 26 streaks rushing in, the centre clear, and only in
  first person (it tinted the whole frame, also in third person, #5). She lands 0.9 m clear of the ally (#6). The
  arrival's ring is 1.4 m (a 3.2 m ring read as a shield bubble, #16). Her own arrival's arcs fainter.
- Ally markers: the name in blue caps under the pips (players and named mobs), an open "v", clear above the head;
  allies' Minecraft name tags hidden in hero mode (#8).
- Suzu's flower and the ofuda's ground flowers blended teal at 70% (they were emerald and opaque, #14, #25).
- Hero select: the model larger, its legs running on behind the roster under a dark band, no hard edge (#13).
- Kitsune Rush's fox (#1): it was there all along, but low, fast (20 m/s) and behind a bright glow where each gate rose.
  Drawn 1.4 times its model's size (ours), with a cyan wake and glow; the gates' rising flash much fainter. Played: a
  fox summoned standing (`foxs_sheet`), the rush from the front (`foxh_sheet`).
- Not ours: the hooked idle talismans (#4) and the high-knee strafe (#7) are in Blizzard's own clips (the survey's
  renders of A3A7 and A8F3 show the same).
- Played (dev harness, 1080p): every HUD state (`hud5_*`), the select screen (`sel4`), Swift Step, low health and
  allies (`r2_sheet`), chat (`hud5_rest`).

**Swift Step's slash arcs** (HANDOFF's missing effects; the effects research: 7 arcs of the half-cylinder shell 10ADC
with streak bands, size 3-3.7, 0.24-0.4 s, random rotation). A new effect shape, a curved band round part of a
cylinder in any orientation, spinning about its axis and fading toward its ends, drawn with the game's band mask:
seven at each arrival, each turned its own way. Played with the game frozen at the arrival (`arc_sheet`): swirls
round the arrival point among the petals, gone in a quarter second; her own arrival in first person stays clear.

**A kill feed** (critique #44; Overwatch's, top right). Who killed whom with what, for kills by a player playing a hero
and every player's death, seen within 64 blocks: names on their side's colour as each player sees it (blue theirs, red
the other), a hero's portrait beside their name, the weapon's icon between (the kunai's; an arrow for quick melee or a
mob's hit), this player's own kills framed white; six lines at most, six seconds each. Minecraft's toasts live in the
same corner: the feed starts below any showing. Played with two clients (`kf2_sheet`, `kf3_z`): Kiriko's kunai kill
on a zombie and quick melee on a pig (her portrait, framed), a zombie killing the other player ("ZOMBIE > VIEWER", red
and blue), the feed stepping down under the advancement and recipe toasts.

**She leans with her aim, seen from another player** (HANDOFF's missing third-person aim lean), **and a second dev
client to check it.**
- Overwatch's aim pose sheet (A71F, additive) under her: its data turned out to be three rows of 21 frames (aim yaw
  left, centre, right; each sweeping aim pitch, frame 31 neutral). Her body faces her aim, so only the centre row is
  used, on her named upper-body bones (its unnamed helper bones swing up to 177 degrees and its legs a little: left
  alone). The head turns only the pitch the sheet leaves (about 70%), or it bowed too far.
- Played with a second player: the first try had the row backwards (looking down raised her ofuda hand overhead);
  flipped, she leans back with the hand up looking up and bends forward looking down (`mpm_sheet`, `mpn_sheet`).
- `gradlew runClient2` starts a second dev client ("Viewer", its own `run2/` folder and harness port 25600:
  `OC_DEV_PORT=25600 py tools/dev.py ...`); harness `connect host:port` joins a server or LAN world (open one with
  `/publish true 25565`), `players` lists the players a client sees with their yaws.
- Played with Viewer as her ally (`mp1_sheet_v`, `mp1_sheet_k`): Viewer sees and hears her kunai and ofuda ("Ofuda
  thrown"), is healed from half health to full, sees her Swift Step arrive ("Kiriko appears", "Kiriko vanishes"), her
  Suzu flash white ("Suzu rings", "Kiriko: Protecting"), and her Kitsune Rush with the friendly line ("Kiriko: Let the
  Kitsune guide you!"), the gates and tiles; Kiriko sees Viewer's health pips over its name tag. A misreading on the
  way: from the side her idle looked turned 90 degrees, but her idle is a sideways fighting stance (`players` showed
  the right yaws; `mpgz_sheet`).
- Swift Step lands half a metre clear of the ally (it was 0.1 m: her camera was in the other player's face), closer
  only when there's no room. Played: onto Viewer from 9 m (`mp2_step`).

**A reload animation** (HANDOFF's missing list; seen every 15 kunai). The animation research had left one
start-middle chain unplayed (aliases 0x16E then 0x812, 0.2 s + 0.8 s) and guessed it was the reload; checked by eye
on the first-person survey renders: A49C flicks the held ofuda away, A49D brings the hands back crossed as fresh kunai
and ofuda appear. Its third-person twins (AD90, AD94) bring the arms in from wide to the hold. Added to both clip maps,
both models re-exported from the archived build (Overwatch closed), and played on R, on an empty clip, and when only the
ofuda run out (one animation for both, as in Overwatch). Played: first person stepped 3 ticks at a time with the game
frozen (`rl1p_sheet`), third person from the front frozen and in real time (`rl3p_sheet`, `rlrt_sheet`). One frozen
frame showed a leg raised; real time never did (the frozen stepping, not play).

**Allies' health over their heads** (critique #21; Overwatch shows its teammates' health the same way, white pips
over a cyan chevron). Players and pets always (40 m), villagers, golems and allays only when hurt or within 8 m (a
village would otherwise be a wall of bars); one pip per 25 health up to 20 (a golem's 1250 shares them out), smaller
further off, through walls as Overwatch's are, hero mode only. Played (`al1_*`): a villager near and full (shown),
one far and full (hidden), one far and hurt (half its pips), a tamed wolf 26 m off (4 pips), a hurt golem behind a wall
(20 pips, 60% lit); from 14 m further back (smaller, the near one gone at full health); in Minecraft mode none.

**Critique, second round: how she stands, low health, Suzu's white flash.**
- She faces her aim in third person (#10). Minecraft turns a player's body up to 75 degrees toward where they move; on
  top of Overwatch's strafe clip (legs stepping sideways under a body facing forward) that read as a split from the
  side. Overwatch's heroes face their aim and step in any direction with the directional clips, so her model now turns
  with her head (on a wall, still the wall). Reproduced first: strafing seen from the front showed her in profile
  (`st_front`); after, she faces the camera and skips sideways (`st2_sheet`, right, left and back). The Suzu throw's
  high kick from the critique's capture didn't come back (`st_sheet`, second row): the throw plays on her upper body only.
- Low on health (under 35%) the screen's edges glow red, stronger the lower, pulsing slowly (#20). Played: 38 of 250
  (`cl1_lowhp`), gone once healed.
- Protection Suzu turns whoever it cleanses white for 0.65 s, fading (#36; the effects survey's overlay 03C3): any mob
  through Minecraft's white overlay (a creeper's flash), the hero model, and her own arms in first person. The server
  sends each cleansed entity (`suzu_cleansed`). Played: a villager beside her and Kiriko herself, front view
  (`cl1_suzu_a`..`c`, `cl1z`), and first person (`cl1_suzu1p_a`).

**The critique's list, first round** (`tools/reference/critique-2026-10-26.md`: a critique sub-agent's 46 findings,
our screenshots measured against Overwatch frames; numbers below are its items).
- HUD:
  - No Minecraft block outline in hero mode (#3: it framed the crosshair at every wall climbed).
  - Cooling down: the icon stays, darkened, behind a ragged ink splash with drips, the seconds thinly outlined (#4).
  - Ult meter: 80 smooth ticks shading dark to bright orange, the unfilled ring almost bare, a fine dark outer circle, a
    brownish inner one, the disc 75% dark (#5, #26). Ready: the blue ring in four bands with a soft halo and white
    triangles at 3 and 9 o'clock (#14). It empties the moment Kitsune Rush starts; the "KITSUNE RUSH" caption is gone
    (#13).
  - Ammo text 18 px, anchored clear of the icons (#6). Key labels lower and narrower, filled white under a ready
    ability (#7). Ready and pressed boxes taller with a white underline, cooling-down boxes shorter and lower (#22).
  - The panels' sloped lines are smooth (soft-edged textures, not stepped fills), with a visible glow (#23). Bigger mice,
    white with a dark outline and the button split showing (#24).
  - The volley bar's segments lean 45 degrees and tilt 12; spent ones are light outlines over a dark fill (#25).
  - Health number smaller, pips 24 px wide, a partial pip filling from the left (#29). HUD text has a soft shadow
    instead of Minecraft's hard grey one.
  - Found on the way: Minecraft's mipmapper treats any texture with transparency as a cutout and adds 2.5% alpha to
    every pixel of the smaller mips, which drew a faint box round each HUD shape (seen round the volley bar against the
    sky). HUD and effect masks now average plainly (`HeroTexture` takes a mipmap strategy).
- Hero select: the model large from mid-thigh up, its legs cut off above the roster (#32); no hotbar, HUD or held hand
  behind the screen (#34). The Esc menu shows the sub-role too (#42).
- Effects:
  - The homing ofuda's gold is blended rather than added (added over grass it turned lime), its glows smaller; the same
    for its heal flower (#1). The ground hit's glow kept under a metre (#39). New: soft (blended) effect textures and
    trails (`EffectArt.get(.., soft)`, `Fx.soft`).
  - Suzu's glows lifted off the ground: a camera-facing glow centred on it was cut off flat (#8). Its 5 s ring soft
    gold (#38).
  - Her own Swift Step arrival in first person: no flash or puff on the camera (the white disc by LSHIFT), the petals
    flung out from her feet (#9). Petals tinted teal and narrowed (they were round white dots, #15).
  - Torii gates translucent, fading out within about 3 m of the camera, per corner (#12, in part: no fox yet).
  - Climb dust in the game's light warm colour (#40: it came out dark brown).
- Not bugs: the white pixel squares round the healed villager in the critique's captures are Minecraft's death poofs
  from the villager the effects test kills just before (seen again, then checked with the heal effect alone). #41
  asked for ofuda on the left button: the owner chose the right (HANDOFF). #33 (abilities shown under the name): ours on
  purpose, Overwatch's details are still behind F1.
- Played (dev harness, 1920x1080): every HUD state (`hud4_br_sheet`, `hud4_ult_pair`, `hud4_mid_pair`: rest, spent,
  cast, cooling down, both cooling down, reload, ult ready, rushing); every effect (`fx7_sheet_a/b`); Swift Step and
  Suzu in first person with the game frozen mid-effect (`p1_sheet`, `p1_burst`); a fresh survival world (`pb1_*`,
  `pb2_*`): the select screen, joining, a night fight with two zombies on Normal (killed one with kunai, the other
  killed Kiriko: health read 204, 67, 9, then dead; respawned with the hero HUD back), Suzu at her feet, ofuda, Swift Step, Minecraft
  mode's HUD and pause menu, the Overwatch menu, a wall up close in both modes (outline only in Minecraft mode).

**The game's own sounds** (owner: "it should use actual assets every time there is one in overwatch"). A sound
sub-agent traced which of Kiriko's effects plays which sound bank in the archived build, which banks are Wwise layer
containers (several files played at once) and which audience hears each (her own player or everyone else):
`tools/reference/kiriko-sounds.md`; the sources and how they combine are in `tools/soundmaps/kiriko.txt`.
- `build_asset_pack.py sounds` mixes the layers Overwatch plays together into one file per variant with ffmpeg (each
  layer's delay and gain from the map, mono so Minecraft can place it, kept below full scale: the research found hits
  and Swift Step's cast clipping), up to 8 variants an event: 44 events, 199 files in the local pack. Without ffmpeg it
  copies the first layer only.
- Kiriko's own player hears the first-person recordings and everyone else the third-person ones (throws, the kunai
  reload, Kitsune Rush's cast); the headshot ding only reaches her. Swift Step: she hears her hand sign, the others her
  departure.
- New: each of the six torii gates chimes its own note, a "not now" click when Swift Step has no ally in view, the
  climb's start and its pull over the top, the third-person kunai reload. The ofuda's reload sound is gone: Overwatch
  has none (one reload for both weapons).
- Still Minecraft stand-ins (their banks weren't extracted): a kunai hitting a block, the melee swing. Not yet: the
  looping sounds (kunai and ofuda in flight, the rush's path).
- Harness: `soundinfo <event>` lists the files behind an event (checked: kunai.throw, kunai.throw_3p, ofuda.heal,
  rush.gate_3 and voice.swift_step come from the pack).
- Played with subtitles on (`snd_real2`, `snd_real3`, `snd_real_sheet`): kunai (left button), ofuda (right), Suzu,
  Swift Step with no ally (the click) and onto a villager ("Kiriko appears", "Kiriko: I'm here"), a reload ("Kiriko
  reloads kunai"), Kitsune Rush ("Kiriko gathers spirit", "Torii gate rises" six times). No sound errors in the log.

**Kitsune Rush's path is paved with talismans** (the effects research: two tile effects, a rounded card about
0.56 x 0.29 lying flat for 11 s; the reference video: "teal glyph tiles cover the ground ahead"): three glowing card
tiles across the corridor every 1.5 m of the fox's path, held while the rush lasts. Played: the rush in third
person from behind and in first person (`rush_tiles_sheet`).

**The hero HUD rebuilt like Overwatch's** (#8; spec: the owner's gameplay screenshots plus
`tools/reference/kiriko-reference.md`, a reference sub-agent's measurements from the same video at 1080p).
- Laid out in pixels of a 1080-high screen and scaled to the window, so it looks the same at any GUI scale; both side
  groups curve up toward the centre as Overwatch's do (2.6-4.4 degree tilts, one curve formula).
- Bottom left: the portrait cut to a shield with a light-blue border, a "+" box, `250 | 250` (max smaller and dimmer),
  one white pip per 25 health (a nearly full pip reads full), a name plate with a glowing blue underline.
- Bottom centre: the ult meter: a dark disc, 60 radial ticks filling clockwise from 12 in orange, the charge in
  italic Big Noodle; ready: a white disc with the fox emblem in a glowing blue ring, the Q label inverted; running:
  white ticks counting down the rush.
- Bottom right: ability boxes (ready off-white with a black icon, just used coral, cooling down dark with an orange
  fill rising and the whole seconds in an outlined italic number, a cyan flash when back), key labels under them;
  the ofuda and kunai panels between bright blue lines, `ammo | clip`, and a mouse with the fire button in orange.
- Middle: Overwatch's "+" crosshair instead of Minecraft's (and its attack indicator); the five-segment ofuda counter
  under it (one segment a volley, spent ones from the right as dim outlines, a white flash on the refill); Swift
  Step's target as cyan corner brackets in a diamond on the ally, with its key.
- Minecraft mode keeps Minecraft's HUD plus a small ult meter right of the hotbar and "G: HERO MODE".
- Chat moves up above the portrait in hero mode (it sat on the health).
- Fonts: Overwatch's own (Futura No.2 D DemiBold for numbers and labels, Big Noodle Too Oblique for big numbers),
  read from the player's install into the local pack (`build_asset_pack.py fonts`; a fonts sub-agent found them in
  the game data: `tools/reference/fonts.md`). The jar's font files only point at Minecraft's font; `.ttf`/`.otf` are
  now on the build's forbidden-assets list.
- Shapes (discs, rings, the ofuda segment, the mouse) are drawn at load as smooth masks (HudShapes): original, not
  from the game.

**A sound for every moment** (owner: "Sounds should also very much use the real assets"). 22 new sound events:
kunai throw / hit / headshot / hit on a block / reload, ofuda throw / heal / hit on a block / reload, Suzu throw / burst,
Swift Step cast / departure / arrival, the wall climb's scrape, Kitsune Rush's summon and each torii gate, quick melee
swing and hit, and voice lines on Swift Step, Suzu and healing (spaced 3 s apart, by chance). The jar plays vanilla
stand-ins (the old pitches); the local pack replaces them with the game's recordings (being mapped by a sub-agent; the
voice lines stay silent until then). Subtitles for each, and the subtitle box moves up in hero mode (it covered the ammo).
- Played with subtitles on: kunai, ofuda and Suzu throws show "Kunai thrown", "Kunai strikes", "Ofuda thrown",
  "Kiriko draws ofuda", "Ofuda scatters", "Suzu thrown", "Suzu rings" (`snd_subs*`).

**Hero select like Overwatch's 2026 screen** (#7; spec: the reference's section 6, from the same video at t=500).
- The hero itself large in the middle: the real 3D model (the player drawn as the previewed hero, following the mouse)
  when the pack has it; otherwise the hero's card art fading out at the knees, or the bust (Sombra and Illari have no card
  art in the extraction). "HERO SELECT" top left in Big Noodle, the name huge top right with role, sub-role and health
  (sub-roles from the wiki's infoboxes: Kiriko medic, Lucio and Sombra tactician, Illari survivor; the wiki lists Sombra
  as a support since 2026, so her role stays as it was).
- The roster along the bottom in role groups with a role badge, header and rule; the pick framed in orange with its
  name tag; heroes not playable yet dimmed "SOON"; an orange READY button (grey "COMING SOON" for those). Key hints along
  the bottom: F1 hero details, Esc keep hero / play as yourself.
- Overwatch hides the abilities behind F1; here their icons and keys show under the name, and F1 adds names and
  descriptions in a panel.
- Played: the screen on joining (screenshots `select_v2`..`v6`), F1 details on and off, arrows through all four heroes
  (Kiriko's model, Lucio's faded card, Sombra's bust), READY by click and by Enter picks Kiriko and enters hero mode.

**First-person screen effects** (the reference, section 2):
- Swift Step: the screen's edges flash teal and streaks rush in as she steps.
- In Kitsune Rush's path: a cyan mist at the screen's edges, pulsing, and light streaks flying out past.
- Each ofuda throw: a small soft golden puff at her fingers.
- Effects fade out as they come near the camera (a petal from her own arrival covered the HUD); the hand puff opts out.
- Played: Swift Step and rush in first person (`scr_sheet`), ofuda in the open (`puff2`: first try was a big yellow blob
  with the talismans' own glow blazing at the hand; now small puffs and faded talismans near the camera).

**Her coat no longer clips through her legs** (owner: "kiri's fabric things being clipped into legs"). Overwatch moves
cloth bones only with physics, never with clips, so her 24 coat-tail chains (7-8 bones each, hanging from the hips)
stayed rigid while the thighs swung through them. New ClothSim: per frame, each chain is pinned at the waist, pulled
back toward its drape (firm at the top, loose at the hem), swings with gravity, trails behind her motion, keeps its bone
lengths, and is pushed out of capsules around the thighs and shins, lifting outward over a leg rather than parting around
it. The trouser cuffs (5-bone chains on the knees) are left as they are. Stiffness, damping and radii are ours (the
game's cloth settings aren't in what we read).
- Reproduced first: strafing in front view, her thigh passed through the coat panel (`cloth0_g`). After: the coat
  swings and trails while running (`cloth1_*`), and the strafing leg goes under the coat, not through it
  (`cloth2_f/g`). A first try pushed points straight off the leg and the chains parted around it: still clipping.
- **The Suzu bell no longer sits in her hand while she runs, strafes, jumps or falls**: those clips carry it (the props
  survey), the game hides it until the throw; now it shows only during the throw (seen in `cloth2_*`).
- Suzu's flash is smaller (a burst at her own feet whited out the screen in third person).

**Real Overwatch effects instead of Minecraft particles** (owner: "I noticed you are still using minecraft assets like
particle effects for ofuda trails. Thats not how ofuda look in game"). An effects sub-agent read Kiriko's effect files
from the archived build (their particles, ribbons, meshes, timings, colour ramps: `tools/reference/kiriko-effects.md`;
DataTool can't export effects, so it parsed them itself); `build_asset_pack.py effects` copies the masks and converts
the torii gate mesh (new `tools/owm_static.py`) into the local pack.
- New client effect system (client/effect): camera-facing sprites, flat decals and rings, streaks, a dome, meshes and
  ribbon trails, drawn additively through a registered pipeline after the world, on the game clock. Masks coloured at
  load with the game's gradient maps (teal, homing gold, kunai cyan, Suzu blue and gold).
- The server sends effect events (EffectPayload) instead of particles. Every Minecraft particle the mod used is gone
  (ofuda dust, kunai crits, Suzu dust/end rods, Swift Step cherry leaves, Kitsune Rush dust and soul fire, the melee
  sweep).
- Ofuda: a ribbon and a glow on each talisman, teal or gold when homing; a five-petal flower on the healed ally, a
  flower decal where it hits the ground. Kunai: cyan ribbon and lens glints; six cyan sparks off a wall. Suzu: ribbon
  and sparkles; the burst's dome, blue ground wave, flower, flash, and a thin gold ring held 5 s. Swift Step: teal rings,
  a petal burst, a flash at both ends. Kitsune Rush: teal smoke at the cast, **six glowing torii gates (the game's own
  mesh) rising as the fox passes**, ground ripples, speed lines on allies, petals from the fox, a puff when it vanishes.
  Wall climb: dust puffs at the hands.
- Swift Step now lands beside the ally on Kiriko's side (it put the camera inside the villager's head) when there's room.

Played through the harness (screenshots `run/screenshots/fx2_*`, `fx3_*`, `fx4_*`, `fx5_*`): ofuda homing on a
villager (gold), ofuda at the ground (teal flowers), kunai into a wall (sparks), Suzu at the ground (dome, wave, gold
ring), Swift Step to the villager from behind, Kitsune Rush from behind (gates, ripples), wall climb (dust). Fixed on the
way: glows stacked into a blown-out yellow blob (one glow per projectile now), Suzu's ring lit its whole 8 m disc (rings
use only their bright edge now), the gates' beams stood upright, the climb dust spawned inside the wall.
- Not yet: real sounds (being mapped), the effects' enemy-red view, Suzu's white outline on allies, the floating talisman
  slabs on the rush path, slash arcs at Swift Step's arrival.

**Overwatch's controls and menus in hero mode** (owner: "Hitting G toggles between all keybinds. So esc in minecraft
mode opens minecraft settings. Esc in hero mode opens overwatch settings").
- Hero mode has its own key set (HeroControls, saved in `config/overcraft-hero-controls.json`): move, jump, crouch,
  primary/secondary fire, abilities, ult, reload, quick melee, interact, change hero, Minecraft mode. In hero mode
  Minecraft's gameplay keys are silenced (moving, attack, use, pick, drop, inventory, offhand, sneak, sprint); in
  Minecraft mode the hero's are. Chat, menus, F-keys and the hotbar's number keys work in both. The scroll wheel no
  longer changes slots in hero mode (it dropped you out of hero mode).
- Defaults are Overwatch's keys, with the owner's fire buttons (2026-10-25): **LMB kunai, RMB ofuda**. The options name
  them Overwatch's way (Primary fire = Healing Ofuda, on RMB; Secondary fire = Kunai, on LMB). For a few hours of this
  night the defaults were Overwatch's own (LMB ofuda) by mistake; put back before anyone played it.
- New Interact key (F, Overwatch's): doors, chests, buttons and villagers in hero mode, since the fire buttons don't.
- Esc in hero mode opens Overwatch's menu (big italic items: Resume, Options, Change Hero, Minecraft Menu, Save and
  Leave); Esc in Minecraft mode opens Minecraft's. Options: tabs (Controls; Video, Sound and Mouse open Minecraft's
  own screens), the hero's actions by section with the hero's names ("PRIMARY FIRE  HEALING OFUDA"), click a key box
  then press a key or mouse button (Esc cancels, Delete clears), shared keys in red, Restore Defaults.
- Minecraft's Controls screen now lists only G (hero mode) and H (change hero) under Overcraft.

Played in the dev client at 1920x1080 through the dev harness (the desktop was locked, so no real mouse; new harness
commands `press <key>` (a real key event through Minecraft's keyboard handler), `screenclick x y`, `window w h`,
`tutorial`, `ult <percent>`), screenshots `run/screenshots/hud_v2_*`, `menu_v1`, `options_v2`, `hud_rebound`:
- HUD at rest, ult 59% (ticks to 7 o'clock), Suzu cooling down (12, orange fill low), ofuda 2/10 (one segment lit,
  four outlines), health 175/250 (7 pips white, 3 dark), Minecraft mode (small meter, hint). Compared region by
  region with the owner's screenshots at 2-3x zoom.
- Keys: W moves 5.5 m/s; E throws Suzu with no inventory; LMB throws ofuda (10 to 4), RMB a kunai (15 to 14); G to
  Minecraft mode and back, staying put both ways; E in Minecraft mode opens the inventory and throws nothing;
  crouch; wall climb up an 8-block wall and over.
- Menus: Esc in hero mode opens the Overwatch menu, Options, rebinding Ability 2 to C (saved; C throws Suzu, E does
  nothing, the HUD label reads C), Restore Defaults, the Video tab and back, Minecraft Menu (vanilla pause), Change
  Hero (select screen); Esc in Minecraft mode opens vanilla pause; F opens a chest while RMB at it throws a kunai.
- Not tried: the real mouse and keyboard, scroll wheel, a second player, a controller, other GUI scales and window
  shapes than 1920x1080 and 854x480.

## 2026-10-25

**Kiriko's real model in game** (branch `feature/kiriko`; the model itself stays local, #6). Overwatch build 154088
downloaded to the archive drive and read with DataTool (offline, Overwatch closed); Kiriko's model, 330 clips, the
Kitsune fox, her weapons and 2265 voice lines extracted (`E:\Overwatch Archive\README.txt`). New tools:
`tools/owm_survey.py` (Blender + overtools' io_scene_owm: survey clips, export a .glb with picked clips) and
`tools/owm_previews.py`; which clip is which: `tools/clipmaps/kiriko.txt` (the owner spotted the wall climb).
- HeroAnimator: finds Overwatch skeletons' bones (`Spine_1`, `Head`) as well as ValveBiped; 8-direction run and
  crouch-walk (falling back to 4 directions); run/crouch clips play at a rate that matches the ground speed (the
  clips cover 3.4 / 2.7 m/s, heroes move 5.5 / 3); climbing draws the model 0.3 m back from the wall (Overwatch's
  climb has the hands 0.6 m ahead of the feet: in Minecraft they were inside the blocks).
- HeroModelRenderer: held props the current clip doesn't use (Kiriko's Suzu, ofuda) stay hidden instead of lying at
  her feet. HeroTexture: model textures filtered smoothly with mipmaps (DynamicTexture's nearest-neighbour sampling
  made a 2048 px texture look like pixel art).
- Exports at Overwatch's 30 fps (Blender's 24 made every clip 25% slow).
- Dev harness `state` reports the playing clip (`anim`).

Played in the dev client through the dev harness (keys, camera, screenshots in `run/screenshots/k_*.png`; desktop
control was declined from the phone, so **not yet played with the real mouse**), fresh flat world "KiriTest":
- Join: hero select shown; Kiriko picked (harness `hero kiriko`). Renders textured, right way round (front: face and
  mask; back: hair), feet on the ground, idle holding a kunai, nothing at her feet (k_41/k_42).
- Run forward, back, left, forward-right: each plays its own direction's clip mid-stride (k_sheet_run).
- Ctrl crouch: crouch idle, then crouch-walk lower than the run, higher than the crouch idle (k_sheet_heights).
- Jump and fall from 12 blocks: feet-tucked air pose, then `land`; no fall damage (health 20 before and after).
- LMB kunai: arm throw over the legs' pose, kunai flies, ammo 15 to 14. RMB ofuda: arm up with talismans, ofuda fly.
  E Suzu: flies, 12.9 s cooldown, no body animation (clip not found yet).
- Wall climb into a 10-13 block stone wall: `climb` steady for the whole climb (15 ticks sampled), hands reaching
  overhead at the wall (k_sheet_climb4); before the 0.3 m shift the arms were hidden in the wall (k_sheet_climb3).
- Water: wades with the run cycle (no swim pose). /kill: death screen; the body falls as the Minecraft player (#9).
- Rejoin: hero select again and the hero reset (#9 asks whether that's intended).
- Not tried: mobs, allies (Swift Step, ofuda healing), Kitsune Rush, respawn, slots 2-9, second player, the Nether.
- Filed: #7 (select screen like Overwatch's; its cards also overlap the kit text), #8 (HUD like Overwatch's), #9
  (animations still missing: death, swim, Suzu, Swift Step, ...).

**Later the same day** (still uncommitted, waiting for the owner's real-mouse play), played through the harness:
- Death (#9): the renderer remembers each player's hero, so a dying hero keeps the model and plays `death` (the weapon
  is gone the moment they die). Seen: she falls backward, then Minecraft's death puff (k_sheet_death2). Respawn
  (new harness command `respawn`, what the death screen's button does): back to `idle` as Kiriko, hero select opens.
- Climb over the top (#9): running out of wall while still rising plays `climb_top` (5-block wall: 13 ticks `climb`,
  then ~0.3 s `climb_top`, then airborne).
- Suzu throw and Swift Step clips (#9): found by which clips move the held props' bones (`throw_suzu` = AD82, an
  overhand lob; `swift_step` = A50A, arm thrust forward: both guesses until compared with footage).
- Kiriko's kit against real targets: kunai on a husk 20.0 -> 15.28 health (60 Overwatch damage less its 2 armor:
  exactly Minecraft's armor formula); ofuda heal a hurt villager 10.0 -> 20.0 in 2 s (the first try read a village
  villager by mistake: not a bug); Swift Step z -29.5 -> -23.5 next to the villager, 7 s cooldown; Suzu 14 s
  cooldown; Kitsune Rush with the ult filled by advancements (2725 = the cost): 7.15 m/s in the corridor (5.5 +30%).
- Kitsune Rush's fox: a KitsuneEntity (not saved, not hittable) follows the corridor's head at 20 m/s and vanishes in
  a puff when the run ends; clients draw it with the fox's Overwatch model galloping (hero_models/kitsune.glb, clips
  in tools/clipmaps/kitsune.txt), full bright. Seen from the side running out of Kiriko (k_sheet_rush).
- UI from the game's own art (#7, #8; owner: "Ui should use game assets as well"): `build_asset_pack.py ui` copies
  each hero's portrait, card, full-body art, ability and perk icons (DataTool extract-hero-icons) into the local pack,
  with .mcmeta blur for smooth scaling. Select screen: card art large on the right, ability icons in the kit, real
  portraits in the roster ("soon" greyed), key column sized to the longest key, descriptions only when there's room
  (k_102). HUD: portrait by the health, ability icons dimmed with the seconds left, kunai icon by the ammo (k_101).
  Without the pack, the old drawn placeholders.
- Seen, not fixed: Hero.SOMBRA is listed as a Support; she's a Damage hero in Overwatch.
- Quick melee, every hero's (key V, Overwatch's default): 40 damage to every enemy within 2.5 m in front (45 degree
  half-angle: ours), very small knockback, 1 s cooldown from the press, 0.528 s weapon recovery (wiki "Melee").
  Played on a husk: 20.0 -> 16.85 (40 less its armor), a second V 0.5 s later did nothing (cooldown), a third after
  the cooldown 16.85 -> 13.70; the animator played `melee_2`.
- Role badges from dump-ui-textures (tank, support, damage) beside the role on the select screen (k_105).
- Treading water plays the air pose (Overwatch has no swimming).
- First person: Overwatch's first-person clips aren't in the extraction (all 330 are 3rd-person; see HANDOFF).
- Filed #10: Mercy (owner).

**Owner's play notes, fixed** (owner played the jar; then real mouse/keys via desktop control where Windows allowed,
the harness otherwise; screenshots run/screenshots/k_12x-k_13x and the h_* captures in the session scratchpad):
- Projectiles drawn as flat camera-facing sprites: now the kunai/ofuda/Suzu Overwatch models (projectile_*.glb),
  long side along the flight. Suzu seen as its 3D bell in flight; kunai too fast to catch on camera.
- Climbing a short wall launched the model above it: climb_top's root motion (bone_0001 rises 2.2 m) is now ignored
  (Minecraft moves the player). 3-block wall: climb, climb_top, lands on top, model stays with the player.
- Kunai throw "jumps into her": the clip starts at the release (arm cocked behind, left hand); actions now swing out
  to their first frame over 0.1 s, then play. Seen: arm out, then sweeps forward.
- Idle was the "hackles up" pose (B00B); B033 tried next is airborne (feet 0.15-0.4 m up). Neither is right: a
  research agent is mapping her animation data (tools/clipmaps/kiriko-research.md when done).
- Crouch idle (CFF8) is a phone-typing emote (owner): dropped; standing crouched holds the crouch-walk pose.
- Minecraft mode (slots 2-9) showed Alex: the chosen hero now syncs to every client (attachment registered at mod
  start: Fabric agrees on synced attachments while connecting), so players keep their hero's model out of hero mode.
- Couldn't jump onto a 1-block step except facing it (wall climb): Overwatch's jump peaks at 0.98 m. Ledge assist
  (ours): in the air, pushing into a ledge at most 0.3 m above the feet lifts the hero onto it. Before: strafing
  into a step stuck at x 41.7; after: strafing, backing up and facing all cross it.
- Ofuda throw made her look up: that clip (B104, a guess) is dropped until the research says which is right.
- Real sounds: OcSounds + the jar's sounds.json (vanilla stand-ins), replaced by the local pack (`build_asset_pack.py
  sounds`, tools/soundmaps/). Kitsune Rush plays "Let the Kitsune guide you!" to Kiriko and allies and the Japanese
  line to enemies, from 64 blocks. Seen as the subtitle "Kiriko: Let the Kitsune guide you!"; not heard (no audio).
- First person (owner: "should look like gameplay"): hero mode draws Overwatch's first-person view model instead of
  Steve's hand. It's Kiriko's own model imported through the Gameplay1P entity (its model look textures only the
  arms/hands, which the 3P export dropped as material-less), exported as hero_models/kiriko_1p.glb with the 1P clips
  (tools/clipmaps/kiriko_1p.txt, from the research), placed with its Camera bone at the eye. Seen: both hands in
  front, ofuda fanned in one hand (k_150); kunai throw plays (k_153-155). Not yet: breathing/sway layers, walk bob,
  Minecraft's view bob/sway on the arms.
- Standing and crouched idles: A6F0 / AEE7 held at frame 0 (the research: their frame follows a game parameter,
  turn-in-place, and holds otherwise). Owner: "much much better".
- Not working with desktop control: F5 and two keys at once (W+Space) can't be sent; computer-use screenshots show
  the game as blank (plain screen captures work); Windows' text-input overlay can block clicks.

**Kiriko, first pass** (branch `feature/kiriko`, not on `main` yet: not played in-game). Compiles, unit tests pass
(units, run speeds, jump apex 0.98 m, 30 m/s fall cap, 0.1 s ground acceleration, Suzu's 7 s straight-up flight).
The dev client launched with the mod loaded, but couldn't be played this session (desktop control needs the owner's
approval in a live message), so **none of this has been played by hand yet**.
- Hero select screen on joining a world (Kiriko playable; Lúcio, Sombra, Illari shown as coming soon); H within 5
  blocks of your bed (or world spawn without one) to change heroes (owner); the pick on joining is free.
- Hero mode: G toggles (owner), or hotbar slot 1. The hero weapon lives in slot 1; vanilla hotbar, hearts, food,
  armor and XP bar give way to the hero HUD (health in Overwatch numbers, ammo, cooldowns, ult %).
- Overwatch movement in hero mode: 5.5 m/s (90% back, 93.3% diagonal back), ~0.1 s accel/stop, jump 5.72 m/s
  (0.98 m), gravity 16.7 up / 17.5 down easing to 30 m/s, Ctrl crouch 3 m/s, no sprint, no fall damage. Air control
  value is ours (none published). The jump uses trapezoid integration: Minecraft's gravity-then-move order peaked at
  0.83 m (caught by the unit test).
- Kiriko (numbers from the Oct 2026 patch notes and the wiki, cited in KirikoStats): kunai LMB (60, 2x head, 0.5 s,
  15 ammo, 90 m/s), Healing Ofuda RMB (12 x2, 7/s, 10 ammo, 0.9 s reload, 18 m/s, 30 m homing lock), Medic 40%
  self-heal, Swift Step (30 m, 7 s, 0.2 s cast, through walls), Protection Suzu (14 s, 4 m, 80 heal, cleanse, 0.5 s
  invulnerable), wall climb (8.3 m/s, 1 s, once per airtime), Kitsune Rush (2725 points, 32.2 x 10 m corridor for 8 s:
  +30% speed, +50% attack/reload, 2x cooldowns, 1 s linger). Global regen after 6 s.
- Ult charge: 5/s, 1 per damage/healing, and advancements (owner): task 10%, goal 25%, challenge 50% of the cost.
- Placeholder art (tools/gen_textures.py) and vanilla sounds until hero assets come from the owner's install.
- Local Overwatch asset pack (#6): the mod mounts `<game dir>/overcraft/overcraft-assets.zip` (dev: `local-assets/pack/`)
  as an always-on resource pack; `tools/build_asset_pack.py` converts a model with Blender into it (checked with a
  test cube); `gradlew build` fails if the jar contains a model/mesh/audio file (checked: a .glb in resources failed
  the build). Nothing renders the hero model yet: that comes with the first real model. DataTool v2.25.0.0 can't read
  the installed build 154504 yet (supports up to 154088): waiting on upstream.
- Issues #1-#5 filed (Juno, Sojourn, communication wheel, emotes, voice lines).

Project started. Fabric for Minecraft 26.3 (Loader 0.20.1, Fabric API 0.165.0+26.3, Loom 1.19); 26.x ships
unobfuscated, so there are no mappings to pick. CLAUDE.md carries over Lethalcraft's working rules.
