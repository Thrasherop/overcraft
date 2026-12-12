# Two-client pass, 2026-12-12 (0.3.170): Kitsune Rush from a real player (#211)

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous pass](../two_client_2026-12-12/run.md)

Base main 65b0d34b (0.3.170 + Junkrat's timer). Overwatch and Battle.net checked closed; one lock holder
(`.oc_client_lock/holder_pvpshown_0414`, removed after); 6.2 GB free before, 4.3 GB with client 1 in. Client 1 `runClient`
("Kiriko", host, the pack moved out of `run/mods` for the pass and back after), client 2 `runClient2` ("Viewer",
`OC_ASSET_PACK` an empty folder). World tour263, opened with `/publish false 25565`; both survival, no teams (players are
allies). Input: harness only. The fixes of 0.3.169 / 0.3.170 had been measured with the dev `rush` (Combat.rush on the player);
this is the real ult.

Viewer as Kiriko at (0.5, -60, 0.5) facing +z, `overcraft ult Viewer 100`, Q; client 1 at z 10.5 in the fox's path, its state
`rushed: true` 1.2 s after. Rounds spent with the left button held, from client 1's synced ammo:

| Client 1 | without Rush | in Viewer's Rush |
|---|---|---|
| Widowmaker, 1 s | 11 | 15 |
| Sombra, 1 s | 20 | 31 |
| Tracer, 0.6 s | 24 (one client, earlier) | 34 |
| Brigitte, 3 s, swings shown / answered | 5 / 5 | 8 / 8, 0 refused |

Viewer's screen (`run2/screenshots/tcrush_viewer.png`): the corridor's marks on the ground and the ally in it, ult at 0.
Client 1: `run/screenshots/tcrush_widow.png`, `tcrush_brig.png`. Logs: no errors beyond the dev accounts' sign-in and the
system report's Win32 call at start.

**Not tried:** the pack on both, a dedicated server, real mouse and keys, Rush on an ally standing outside the corridor (only
in it), Ready Step's or Lúcio's Accelerando's attack speed (they go through the same `Combat.attackRate`).
