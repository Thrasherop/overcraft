# PvP: why hits miss, and what would sharpen it

Up: [map](../README.md). Beside it: [allies](allies.md), [minecraft_26](minecraft_26.md). Asked for by the owner, 2026-12-10: "it just
feels very latency bound"; "identify what could be sharpened and the performance implications"; "we dont need anticheat";
"analyze projectile sizes and hitboxes". **Built: 1, 2, 4 and 5, and the bodies (0.3.147); 3 (0.3.148). Not built: 6, and drawing your own projectile before the server makes it.**

## What was built, and how it measures (2026-12-11)

`ClientShown` sends what the last frame drew (the aim, the eye, up to 12 creatures near the aim) as a fire key goes down and each tick
for 3 s after; `Shown` puts those creatures there while that player's hero runs, then puts them back. One place, so hitscan, melee, beams,
lock-ons and mobs' heads all get it. Projectiles get it by their own tick (`ProjectileShownMixin`, `Shown.flying`): not by starting them
ahead, as idea 4 below says, but by testing each step against the thrower's view at that moment, which is the same picture without a jump.

| Crosshair on the drawn enemy, DevPvp | Before (Minecraft's box) | Model bodies only | Model bodies and what was shown |
|---|---|---|---|
| strafing, body | 17 of 120 | 34 of 61 | 60 of 60 |
| running straight, body | 3 of 120 | 25 of 60 | 61 of 61 |
| strafing, head | | 10 of 60 | 60 of 60 |
| strafing, head, the shooter strafing too | | 4 of 60 | 60 of 60 |
| kunai led at a runner | | 29 of 61 | 59 of 61 |
| kunai led at a strafer | | 30 of 61 | 35 of 61 |
| strafing, head, 80 / 150 / 300 ms added to a round trip | | | 40 of 40 each |

- **Take the places from the frame that was drawn, not when the message goes.** In the middle of a tick the partial tick is already the
  next frame's: 9 cm off for a runner at 60 fps, and shots past the edge of a body missed (53 of 60; 61 of 61 after).
- **Measure bodies from the pose the game draws.** `tools/hero_boxes.py` first posed the models by their clips alone. The aim and the hips'
  turn are laid over them in the game: Ana's boxes came out facing backwards. Now `DevPvp "poses"` records the drawn skin matrices of a bot
  of every hero, and F3+B shows the result over them. Looking found this; the numbers (95% inside) hadn't.
- **A late packet reads as standing still.** The server knows a player's step by their packets; a tick without one is a step of zero, and a
  runner's body snapped upright. `HeroBoxes.run` keeps a run 3 ticks.
- A test aim at Minecraft's middle isn't aim at the body: running, Ana's is 30 cm to one side of it.
- A target the test can kill spoils the rest of the run: the first head shot did. `DevPvp` keeps it alive.

### Your own shot at once (idea 3, `ClientShots`, 0.3.148)

The client works out from the synced state whether its gun fires now, plays the clip, sound and muzzle (and the line, where the bullet goes
exactly where the aim is), and drops the server's copy of that shot once when it comes. The server needed no change. Hit markers, damage,
spread bullets' lines and the projectiles themselves stay the server's.

- At 100 ms of ping each shot is shown about 130 ms before its copy (the ping and the server's tick), 20 heroes' guns tried.
- **A held button is the server's to time.** Counting the gun's rate here alone, the two drifted: after a hitch the client ran 0.4 s ahead for the
  rest of the magazine. Now each copy's lateness against the ping (measured on presses) moves the next shot.
- Fire held through a roll, a grenade, a melee, a reload and an ultimate, six heroes: 7 of 312 shots were shown and never fired.
- D.Va's Fusion Cannons too since 0.3.152: held 2.5 s, 16 to 17 volleys shown, none refused or missed, 129 ms early at 100 ms of lag. Their sound
  and tracers (the `dva_fusion` effect) are shown; Precision Fusion's faster rate and narrowing spread stay the server's.
- Brigitte's Rocket Flail too (0.3.152): a swing each 0.6 s, forehand and backhand in turn, the turn taken from the server's own swings. At 0 ms
  the server's copy can come in before the client's next tick shows its own (a 50 ms tick against a 25 ms trip), which then went unanswered and
  was heard twice: a copy that comes in unannounced is the swing, as for the guns. Held 4 s six times: 7 swing sounds each, as with this off.
- Sigma's Hyperspheres too (0.3.153): a volley each 1.5 s, its clip (`spheres_0/1/2`) taken from the server's own as they come. The
  spheres stay the server's entities; the throw, its sound and the hand's re-forming spheres show early. A tap up to 0.15 s before
  the volley is ready is held by the server (`sigmaBuffer`) and fired, not by the client: that volley comes unshown, heard once.
- A weapon that charges by itself (Illari's rifle) is judged by its charge when the server will judge the press: the synced value is a
  trip old and the press arrives a trip after that. While the sync says 0 (the 0.25 s wait after a shot) the charge is counted from
  when that shot's copy came. Less a tick, and the smaller of the average trip and the last one (a ping that just fell): a refused
  shot is a sound with no shot, an unshown one is only late. Taps 0.6 s apart at 100 ms: 2 of 8 shown before, 8 of 8 after.
  Taps 0.5 s apart land the server at 40 to 43 %, right at the line: those stay the server's.
- Found by a review (0.3.154): a weapon's other possible sound or clip (fire_first or fire) must go once one comes, or it swallows
  the next shot's copy; anything that alternates (a forehand, a cannon side, a volley clip) follows the server's count, plus the
  shots shown since (at 0.15 s a shot, one or two are always on their way); and a button that blocks the weapon on the server
  (Sigma's barrier held out, D.Va's matrix for its least 0.5 s) blocks it here too.
- Tried and dropped (2026-12-11): sending a fire button's release at once, as its press is (only after a tick's hold). The server's
  trigger stays down until the next tick's input, so a 0.1 s Tracer click fires 3 where 2 were shown. With the early release Cassidy
  was unchanged, but Sombra's 0.07 to 0.1 s clicks went from 0 refused to 1 to 4 a run, and Tracer's worse at 0 ms. Reverted:
  the client's shows are paced by its ticks, so ending the server's burst between them cuts shots already shown.
- **The beams (0.3.156).** A beam is held, not fired, so a shot's pacing doesn't fit it; what fits is its start, and its look:
  - Moira's spray and drain beam: their start (the clip, her own start sound) is a `Shot` at the press. Her spray's look is drawn
    from the press (`ClientShots.moiraSpray` feeds `ClientMoira`) until her synced look can have come, and off as she lets go.
    The loops stay the server's: a quick re-press would have the last spray's stop packet end a loop started here (a stop is
    by sound name), and the server's loop start is then swallowed: silence.
  - Her drain's lock stays the server's: it locks enemies, whose place differs between her view and the server's (the gap this
    note is about), so a lock shown here would jump.
  - Mercy's staff locks allies, which hold still enough: her client runs the server's rules (`Mercy.beamTarget`, now taking any
    `Player`; which button holds the beam, `Mercy.beam`) and `ClientMercy.state` hands that to everything that draws her (beam,
    loops, HUD, pose). The lock, unlock, start and end sounds play here, their copies swallowed. A lock the server hasn't taken
    in a round trip is dropped, and that ally isn't picked again for a second.
  - Measured at 50 ms each way: Mercy's beam on the villager 80 ms after the press (before: not yet), gone 150 ms after the
    release (before: still on); heal, boost, heal: the same 10 beam sounds with it on or off, 4 shown 4 answered. At an
    enemy or nobody: nothing shown. Moira: spray and beam starts answered 130-170 ms behind; sounds identical on or off.
- Sojourn's Charged Shot had its own already (`ClientSojourn`). Every hero's main weapon is now covered.
- **Quick Melee (0.3.159):** `ClientShots.melee`, at the tick that sends the press. The server picks one of three clips at random
  (`QuickMelee.CLIPS`) and a hit's or a swing's sound: the client picks its own clip with all three as alternatives (whichever comes
  is swallowed), and the sound by the server's own test run on what it draws (`meleeHits`; the server tests what it drew too, `Shown`).
  First tried with the swing's sound always: a hit then sounded swing and hit (2 + 2 against 2). Left to the server: Brigitte's flail,
  Torbjorn (his hammer), Lifeweaver (his seed), Cassidy in Deadeye, Moira in Fade. At 100 ms each way, every hero, two presses in the
  air: 2 shown 2 answered 0 refused, one swing sound each; on a zombie 2 hits on or off; the fist out 80 ms after the press (before:
  the gun at rest, qm.jpg).
- **Brigitte's melee (0.3.160)** is a swing of her flail (`Brigitte.melee`), shown as one when no swing is under way. Her melee press
  mustn't hold the gun back for a round trip as others' do: holding the flail with two melee taps, 2 of 5 swings came unshown; 5 of 5
  after, the same 5 swing sounds as with it off.
- **Torbjörn (0.3.163):** the client follows his own swap keys (`ClientShots.torbSwap`): the other weapon after the swap's 0.4 s, no
  shot of either till then, and trusts that for a round trip, then the server's mode again. The hammer's swings (held, and Quick
  Melee with it out) are shown like Brigitte's flail. `run/torb.sh` at 100 ms: 7 shown, 7 answered in four runs of five; the fifth
  showed one rivet at the release that the server didn't fire (the edge every held gun has).
- **Over 20 shots a second (0.3.169, #211):** Kitsune Rush takes Sombra to 30 and Sojourn to 24; the client shows a second shot in a
  tick when its pace is under a tick (`ClientShots.tick`). Known limit, left: at 100 ms such a gun shows about 3 shots past the end of
  its clip that the server refuses (Sombra 63 shown for 60 rounds, Sojourn 3 of 50), 0 to 2 without Rush. Likely cause: a copy of a
  server shot the client didn't show (after a reload, before the sync says it's over) is taken as the answer to a pending shown one,
  so the client's rounds left (synced rounds minus unanswered shown) runs high. A fix needs copies told apart per shot. Roster at
  100 ms, held 3 s, with and without Rush: `run/rushall.sh [rush]`.
- **A weapon swap is a new pace, and test at no lag too (0.3.172):** an unshown copy makes the client wait `lastGap`, the last
  shot's gap. Torbjörn's swap from hammer to gun kept the hammer's 0.6 s there against the gun's 0.51, so at 0 ms every rivet came
  before the client's and stayed unshown (1 shown, 5 unshown in 2.5 s, every run); at 100 ms it never showed, the client being
  ahead by the lag. A swap sets the new weapon's `lastGap` and its own `nextAt`, and ends a tick short (the server counts from the
  tick it takes the press). Melee and swap keys follow the server's order (`HeroManager.act`: melee, then the swap), and a melee
  the server takes during a swap is shown during it. `run/torbswap.sh <case> <runs>` at 0, 100 and 200 ms; `OWN=trace` traces it.
- **No lag is its own test (0.3.173):** at 0 ms the client is ahead only by the part of a tick, so a client pace a little slower
  than the server's (Juno's 0.803 s against her tick clock's 0.75; Jetpack Cat's 4.46 ticks against a server rounding to 4) loses
  every shot after the first, where 100 ms of lead hides it for seconds. And after one unshown copy the catch-up must aim a tick
  early: aimed at the copy's own tick, the copy is handled first, every time. Pace the client from the server's tick arithmetic, not
  the stated rate, and run `HEROES="..." run/rushall.sh [rush]` after `up.sh <hero> 0` as well as at 100.

**Two real clients (2026-12-11, 0.3.158):** client 2 (`runClient2`, "Viewer") joined client 1's LAN world (`/publish false 25565`; 26.3's
syntax is `[allowCommands] [port]`), opposite teams (`/overcraft team join red|blue`: by default two players are allies). The target
strafed with its own movement keys, 0.3-0.7 s each way (`run/strafe2.sh`), the shooter's aim held on its drawn middle (`pvp walk Viewer
stand 0` names it for `pvp aim on`), 50 ms added on both clients' uplinks. Ashe aimed down sights, 12 s: 19 of 19 hit, standing or
strafing, 50 ms or none; tested against the server's present it would have been about 24 %. The drawn target was 95 ms behind the
server (a bot: 55): a real player's moves land on the server between ticks. Widowmaker's hip-fire hit about half, standing still
included (31 of 90 standing, 41-50 strafing): that's her 3-degree spread at 15 m, not timing.

Not tried: two machines over a real network. The added lag holds back only the shooter's own messages, not everyone's places on the way in
(a ping there adds to the gap the shooter's view covers, up to 6 m).

## What's wrong

**The shot is tested against where the server has the enemy now, and the shooter sees where they were.** A perfect aim at a moving
player misses, even with no ping at all.

Why, with no ping: Minecraft sends a player's position every 2nd tick, the client then glides to it over a few ticks, the click waits
for the client's next tick (up to 50 ms), and the shot waits for the server's. Measured: the drawn enemy is where the server had them
**130 ms** earlier. At 5.5 m/s that alone is 0.7 m; the player box is 0.3 m from its middle to its edge. Ping adds to it.

| Widowmaker, crosshair held on the drawn enemy's middle, no ping | Hits |
|---|---|
| enemy standing | 24 of 24 |
| enemy running straight across, 5.5 m/s | 3 of 120 |
| enemy strafing, 0.3 to 0.7 s each way | 17 of 120 |
| the same two, players sent every tick (gap 80 ms) | 3 of 90, 10 of 90 |

How far off the aim is, by ping (the recording with the ping added by arithmetic, not played over a network):

| Ping | Running straight | Strafing |
|---|---|---|
| 0 | 0.94 m | 0.77 m |
| 30 to 60 ms | 1.20 m | |
| 100 ms | 1.46 m | |
| 150 ms | 1.71 m | 1.17 m |
| **any, tested where the shooter saw them** | **0.06 m, all hit** | **0.07 m, all hit** |

People lead their targets without thinking, so real hit rates are better than these. But the lead changes with ping, with the enemy's
direction and with the server's load, so it can't be learned. That is the "latency bound" feeling.

**The second half is the silence after a click.** A shot's trail, sound, hit marker and damage number all come from the server, so they
wait a ping plus up to two ticks. One weapon doesn't: Sojourn's Charged Shot is sent on the click, drawn and heard at once, and tested from
where she was when she saw it (`ClientSojourn`, `Railgun.pressedShown`). It's the pattern to copy; it fixes the shooter's side, not the target's.

## Ranked

Costs are estimates unless a line says measured. Ten players, all fighting.

1. **Hit what you saw (do this first).** With each shot the client says what it was drawing: its aim, its own place, and the places of
   the players near its aim. The server tests the shot against those instead of its own. Fixes the table above at any ping. No anticheat
   is needed, so the client can be believed; the server still checks walls, range, team and cooldowns.
   - Network: about 15 bytes per nearby target per shot: about 1 KB/s up from a player holding a fast weapon. Server: the same
     line-against-box test as now, with other boxes: nothing to notice.
   - Price: you can be hit up to your enemy's ping after you step behind a wall. Overwatch has this too. Cap it at 250 ms.
   - Work: medium. The hitscan heroes each have their own shot loop, but nearly all call `Combat.clipEntity`.
2. **Fire on the click.** Send the shot when the button goes down, not at the next tick, for every weapon, as Sojourn's does.
   Saves 25 ms on average, 50 at most. Network: none, the same messages sooner. Server: none. Work: small with 1, in the same message.
3. **Show your own shot at once.** Trail, sound and a hit marker the moment you click; damage numbers still the server's. Hides the
   whole ping. Network: slightly less (your own effects needn't be sent back). Client: none, it draws them now. Price: now and then a
   marker for a hit the server refused (a Suzu, a barrier going up). Work: medium, weapon by weapon.
4. **Thrown and rocket weapons: the same for the target and for the start.** Your own projectile appears a ping late and is tested
   against the present. Draw it at once on your screen, and start the server's copy ahead by your ping (at most 150 ms). Network and
   server: none to speak of. Price: the enemy has that much less time to dodge. Work: large; each projectile needs play.
   Slow ones (Ofuda, 18 m/s) gain little. Do the fast ones first: Kunai, Ana's darts, Railgun, Thorns.
5. **Melee, beams and lock-ons the same way** (Brigitte's flail, Quick Melee, Moira, Tracer's bomb stick). Cost as 1. Work: medium.
6. **Players sent every tick instead of every second.** Built in 0.3.157 (`PlayerIntervalMixin`; "pvp interval 2" puts Minecraft's back). Remeasured then, strafing Tracer bot at 15 m, two runs each: drawn 105 ms behind the server at Minecraft's 2 ticks, 55 ms at 1. Enemies turn 50 ms sooner on your screen (measured: 130 to 80 ms), so
   dodging and tracking feel better. **On its own it fixes no hits** (measured, above). Network: about 13 KB/s more for the whole server
   at ten players. Server: small. Work: tiny. Good with 1, pointless alone.
7. **A wider body for shots only** (next section). No cost. Work: small. After 1: before it, it hardly helps.

Not worth it: a faster server tick (doubles the cost of every mob and block in the world, and changes Minecraft's own timings).
A slow server makes all of this worse: every lag spike is added to the gap, so read `tools/diag_lookup.py` for a "PvP felt bad" report first.

## Sizes

**Projectiles and shots carry Overwatch's own sizes** and mostly say where each came from (the `*Stats` files; not every value was
checked against its source again for this). In metres, radius:

| | |
|---|---|
| Hitscan | Widowmaker 0.04, scoped 0. Cassidy, Ashe, Illari, Ana scoped 0.04. Tracer, Sombra, D.Va 0.02 |
| Fast projectiles | Kunai 0.195, Ana's dart 0.15 (allies 0.3), Railgun 0.175, Rivet 0.175, Thorns 0.2 |
| Slower | Lúcio 0.22, Mercy's blaster 0.275, Ofuda 0.3, Pharah's rocket 0.32 |

**The target is what's small.** Every hero but Sigma and D.Va's mech is hit on Minecraft's 0.6 x 1.8 box. Overwatch's bodies are
wider: its movement capsule is 1.0 wide and 2.0 tall (its real hit shapes aren't in the data we can read). So hits that land on the
drawn body pass through:

| Share of the drawn body outside the box | 0.6 x 1.8 (now) | 0.8 x 1.9 | 1.0 x 2.0 |
|---|---|---|---|
| Widowmaker, standing, from the front | 9% | 2% | 1% |
| Kiriko, running, from the side | 27% | 16% | 8% |
| Ana, standing, from the front | 39% | 26% | 15% |
| Tracer, running, from the side | 35% | 21% | 13% |

The other side of it: a wider box also has more empty air that counts as a hit (Widowmaker standing: 55% of the box now, 66%, 73%).
**0.8 x 1.9 is the one to try**, for shots only: movement, doorways and mobs keep Minecraft's box.

**Alone it barely helps**, because the aim is off by more than any fair box (same recordings, no ping, strafing enemy):
0.6 wide 14%, 0.8 wide 17%, 1.0 wide 21%. That's why it's last.

## Suggested order

1, 2 and 6 together, for hitscan. Play it with two clients and a real second player. Then 3. Then the 0.8 x 1.9 body, judged on top of
those. Then projectiles (4) and the rest (5).

## How it was measured, and what wasn't

`DevPvp` (`dev.py "pvp ..."`, dev only) walks a bot and records, on one clock, where the server has it and where the screen draws
it; `tools/pvp_gap.py` reads that. `tools/hero_silhouette.py` measures the bodies from the models (weapons left out). Recordings:
`E:\claude\mods\oc_scratch\pvp`.

- The bot is moved by the server. A real player's packets also bunch up on the way, so real gaps are likely a little worse.
- Not measured: a real network, a second person, a moving shooter (that run didn't move and is thrown out), projectiles in flight,
  and the network and server costs above, which are worked out from message sizes.
