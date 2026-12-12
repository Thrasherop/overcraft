# Two-client pass, 2026-12-12 (0.3.166): the kill feed for every player (#210) and Torbjörn's hammer

Up: [Techniques](../../../README.md) · [harness](../../harness.md) · [previous pass](../two_client_2026-11-18/run.md)

Base main 998d68cc (0.3.166). Overwatch and Battle.net checked closed; one lock holder (`.oc_client_lock/holder_pvpshown_*`,
removed after). Client 1 `runClient` ("Kiriko", host, its pack moved out of `run/mods` for the pass), client 2 `runClient2`
("Viewer", `OC_ASSET_PACK` an empty folder), both `pauseOnLostFocus:false`. 7.2 GB free before, 3.5 GB with both in. Flat
survival world `tc166`, Normal, `spawn_mobs false`, opened with `/publish false 25565`. Input: harness only. Without the pack
heroes are drawn as Minecraft skins and the feed's portraits as player heads: names and order are what was checked.
Screenshots `run/screenshots/tc166_*` (Kiriko) and `run2/screenshots/tc166_*` (Viewer).

- **A kill 300 blocks away (#210):** Viewer at x 300, Kiriko killed a zombie beside her with kunai: Viewer's feed showed
  "Kiriko > Zombie" below its tutorial toast (`tc166_B_viewer`), as Kiriko's did with ELIMINATED ZOMBIE (`tc166_B_kiriko`).
  (A first NoAI zombie at noon burned to death 21 s after its summon, no hero's kill: no line, rightly.)
- **A player's death far away:** a zombie at Viewer's side (`/damage ... by` it) killed them: "Zombie > Viewer" on both
  (`tc166_C_*`). With `show_death_messages false`, the same: Kiriko no line and no chat line; Viewer, the victim, theirs
  (`tc166_D_*`), as Minecraft's own death message.
- **Minecraft mode:** Viewer pressed G (Minecraft mode); a zombie then killed Kiriko: Viewer's feed showed "Zombie > Kiriko"
  over the Minecraft HUD (`tc166_E_viewer_mc`).
- **Torbjörn's hammer seen by another player (#194, 0.3.163):** Kiriko as Torbjörn, hammer out (2), fire held: Viewer's
  `players` read her animator as `idle+hammer_swing` at every sample for 1.5 s (`tc166_F_viewer_torb`).
- **Logs:** no errors in either client beyond the dev accounts' sign-in.
- **Not tried:** the pack on both (memory), a dedicated server, real mouse and keys, a kill by one player of the other.
