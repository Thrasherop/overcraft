# Shots shown at the press, the whole roster, 0.3.175 (2026-12-12)

Up: [Techniques](../../../README.md) · [pvp_latency](../../../minecraft/pvp_latency.md) · [harness](../../harness.md)

`run/rushall.sh [rush]` after `run/up.sh kiriko <lag>` (fresh client each lag): each hero holds the left button 3 s at an
invulnerable zombie 12 m ahead; shown / refused / unshown (`pvp ownshots stats`). Shown = the client drew it at the press; refused =
drawn, the server never fired it (the worst: a shot that wasn't); unshown = the server's came first (late, not wrong).

| Hero | 0 ms | 0 ms, Rush | 100 ms | 100 ms, Rush |
|---|---|---|---|---|
| Sigma | 2/0/1 | 3/0/0 | 3/0/0 | 3/0/0 |
| D.Va | 20/0/0 | 30/0/0 | 21/1/0 | 30/0/0 |
| Kiriko | 6/0/1 | 9/0/1 | 7/0/0 | 10/0/0 |
| Lúcio | 3/0/1 | 4/0/1 | 4/0/0 | 5/0/0 |
| Jetpack Cat | 13/0/1 | 20/0/1 | 14/0/0 | 21/0/0 |
| Ana | 3/0/1 | 6/0/0 | 4/0/0 | 6/0/0 |
| Sombra | 60/0/0 | 62/0/2 | 60/0/0 | 63/3/5 |
| Brigitte | 5/0/1 | 7/0/1 | 5/0/0 | 8/0/0 |
| Illari | 4/0/0 | 6/1/0 | 4/0/0 | 5/0/0 |
| Juno | 4/0/1 | 7/0/0 | 5/0/0 | 7/1/0 |
| Sojourn | 45/0/0 | 49/1/1 | 47/2/0 | 50/3/5 |
| Pharah | 4/0/0 | 6/0/0 | 4/0/0 | 6/0/0 |
| Tracer | 35/0/2 | 37/0/3 | 31/0/5 | 38/0/2 |
| Cassidy | 6/0/0 | 6/0/0 | 6/0/0 | 6/0/1 |
| Junkrat | 5/0/0 | 5/0/0 | 5/0/0 | 5/0/0 |
| Torbjörn | 6/0/0 | 9/0/0 | 6/0/0 | 9/0/0 |
| Ashe | 11/0/1 | 11/0/1 | 12/0/0 | 12/0/0 |
| Widowmaker | 31/0/0 | 32/2/5 | 31/0/0 | 35/0/0 |
| Moira | 1/0/0 | 1/0/0 | 1/0/0 | 1/0/0 |

(Mercy and Lifeweaver: their left buttons aren't counted shots.) Before 0.3.173 at 0 ms: Jetpack Cat 7/0/9, Juno 1/0/4, Illari 1/0/3.
Widowmaker's 0 ms Rush cell was a one-off: run again three times, 32/0/3 (the first on a fresh client), 35/0/0, 35/0/0.
Known limits left: Sombra and Sojourn in Rush at 100 ms refuse 3 past the clip's end (see pvp_latency, "Over 20 shots a second");
the odd 1 unshown at 0 ms is the first or last shot's tick race.
