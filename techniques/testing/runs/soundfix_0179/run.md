# 0.3.179: the silent sounds (#218), played 2026-12-30

Back to [sounds](../../../sound/sounds.md). One dev client, a flat test world, keys pressed through Minecraft's own keyboard handler (no desktop input);
what played was read from the client's sound engine (which clip file), not by ear. "Old" is 0.3.178 with the players' pack
(0.3.139); "new" is 0.3.179 with that same pack plus `overcraft-assets-addon.zip` in `mods/`.

| Step | Old | New |
|---|---|---|
| Start-up "Missing sound for event" lines | 10 | 0 |
| Kiriko (control): pick, wait 3 s, tap T | speaks | speaks |
| Lúcio, Jetpack Cat, Mercy, Lifeweaver, Ana: the same | chat line only | chat line and a `call_good_job` clip, each |
| Pharah: Jet Dash, melee 0.5 s later | shout dropped 3 of 3 | shouts 3 of 3 |
| Pharah: melee, the dash on cooldown | shouts | shouts |
| Sombra: killed, resurrected by a Mercy on her team, melee | shout dropped 3 of 3 | shouts 3 of 3 |
| Pharah's Barrage | cast and bursts | cast, bursts, end (the old reading stopped sooner) |

- Lúcio in survival at midnight, two zombies, a skeleton and a wolf: shooting and tapping T six times gave six lines.
  Then G to Minecraft mode and Esc: fine.
- The shout has a 4 in 5 chance, so a single miss would prove nothing; 3 of 3 each way does.
- The Mercy was the harness's second player (`bot`), not a second client.

**A test trap:** tapping T under 2 s after picking a hero is silent for everyone, as the select line has the voice.

**Not tried:** a second real player hearing the lines, a dedicated server, the add-on in `resourcepacks/` on an older build,
a 0.3.179 client on an older server.
