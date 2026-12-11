# Diagnostics: finding a lag spike or crash from a timestamp

Up: [techniques map](../README.md). Beside: [harness](harness.md), [hand_play](hand_play.md).

Why (owner, 2026-12-05): players asked for a dedicated server after the 2026-12-01 speedrun, which had "multiple server
crashes", lag and bugs. The owner can hand over a timestamp and the logs; this is what makes that enough. Disk stays quiet
("be careful not to hammer disk too hard").

## What the mod writes (0.3.140 on), in `<game or server folder>/logs/overcraft/`

- `diag-<date>.log`: one line per thing worth keeping, local time to the millisecond (the file's first line names the zone):
  - `START` (versions, Java, cores, max heap, GC, the zone) and `MODS` (every other mod loaded), once per launch;
  - `HB` a heartbeat each minute, per side: the tick's (or frame's) avg/p50/p95/p99/max, slow and spike counts, TPS, heap and
    the minute's GC, the slowest parts, each player (hero, mode, place, health, ping), entities and chunks per dimension, the
    most numerous entities, the mod's own entities, entity tick time by type, the mod's systems' time, packets by type;
  - `SLOW` (a tick over 100 ms, a frame over 100 ms) and `SPIKE` (over 250 ms tick / 300 ms frame), with where the time went
    and where the thread mostly was; `HANG` (still running at 2 s, 15 s, 45 s);
  - `JOIN`, `LEAVE`, `HERO`, `MODE`, `PERK`, `DEATH`, `RESPAWN`, `DIMENSION`, `COMMAND` (a player's), `CONNECTED`/`DISCONNECTED`
    (client), `MARK`, `CRASH`, `REPORT <file>`;
  - every WARN/ERROR in the game's log (any mod's, Minecraft's "Can't keep up!", "moved too quickly"), a repeat within 10 s
    counted, not rewritten; GC pauses of 100 ms or more.
  Earlier days are gzipped.
- `spike-*.txt` (at most one per 30 s per loop, the next one names the biggest it skipped), `hang-*.txt` (written by the
  sampler while the tick is still stuck, so a watchdog kill at 60 s still leaves it), `crash-*.txt`, `mark-*.txt`: whole
  reports. A spike's: the tick's parts (packets, each dimension and its entities, autosave, `overcraft` and each of its
  systems, other), the server (or render) thread's stack every 10 ms from 100 ms in (self, inclusive, the mod's nearest
  frame, the distinct stacks), the last 200 ticks, the state, memory/GC/CPU, and the last minute of the flight recorder.
- Minecraft's crash reports get an "Overcraft diagnostics" line naming the mod's report, with the last 30 s of events.

The flight recorder (`FlightRecorder`) is memory only: 16k entries, every ability press, every WARN, every mod log line,
GC runs, mob deaths, autosaves. It reaches the disk only inside a report.

Caps: 400 reports a day; the folder held under 256 MB (oldest first); lines queue for one low-priority writer thread that
never blocks the game (a full queue drops and counts). A tested session with forced spikes, a hang and a crash: 314 KB.

## `/lagmark [note]`

Any player, no permission needed, 15 s apart: writes a server `mark-*.txt` (the last minute's ticks, the state, two minutes
of events) and has their own game write its `mark-*.txt` too. Tell players: "when it lags, type /lagmark".

## `/bugreport [what happened]` (owner, 2026-12-10)

`logs/overcraft/bugreports/<time>-<player>/` on the server: `report.txt`, `server.txt`, `client.txt`, and any
`screenshot-N.jpg`. Code: `BugReports` (server), `ClientBugReport`, `BugReportScreen` and `BugShots` (client), `BugLog` (what travels).

- Both logs are taken as the command lands, not at Send: minutes of typing would push the bug out of the recorder.
- `client.txt` is the client's snapshot (5 min of events) plus what's on its disk: the day log's last 30 min and its three
  newest crash, hang and spike reports from them. The disk outlives a crash, so "my game crashed, I'm back, /bugreport" works.
- It leaves the player's computer, so `BugLog.redact` takes out the account name in paths and network addresses; the book says
  the log is sent. `server.txt` is the server's own log, unredacted: keep it private.
- Sent gzipped, 16 KB a tick (about 30 KB in all, seen), at most 1 MB; the server takes pieces only for that player's latest
  report, in order, and unpacks at most 8 MB, on the writer's thread. One new report per player per 30 s; an unsent one is
  resumed for 5 min. Past 256 MB the oldest reports lose their logs and screenshots, never `report.txt`.
- Screenshots (owner, #193): the book offers the view as the command landed plus the 7 newest in `.minecraft/screenshots`; only picked
  ones are sent, at most 6, as JPEGs of at most 1920x1080 and 1.5 MB (4K noise, the worst case, came to 1.1 MB), after the log, a
  piece a tick. The server keeps a file only if it starts like a JPEG: treat them as a stranger's files. They're a message of
  their own, so a 0.3.143 game or server still takes the rest of a report.
- The text box is Minecraft's `MultiLineEditBox`: a height of 9 x lines + 5 is what leaves the top line whole when scrolled.

## Reading them

```
py tools/diag_lookup.py <logs folder or zip> "2026-12-01 20:47"     # +/- 5 min: heartbeats, the mod's lines, reports, Minecraft's log
py tools/diag_lookup.py <logs folder or zip> --spikes               # every report, biggest first
py tools/diag_lookup.py <logs folder or zip> --bugs                 # every /bugreport and what was written
```

The server's folder (`logs/`, `crash-reports/`) and each player's `.minecraft/logs/` can all go in one zip.

## How it measures (dev.overcraft.diag; mixins in dev.overcraft.mixin.diag, client in dev.overcraft.client.diag)

- `LoopWatch`: a loop's units (the server tick: `MinecraftServer.processPacketsAndTick`; the server's work between ticks:
  `pollTask` outside a tick; the client frame: `Minecraft.runTick`, in a world only). Phases are added by hooks; what no hook
  measured is `other`.
- The between-tick loop matters: a command, a chunk load finishing or a task another thread queued runs there, outside the
  tick. Before it was watched, a forced 3.5 s stall showed only as "Can't keep up!" (found testing).
- The packets phase is timed after `processQueuedPackets`, not at `tickServer`'s head: a paused integrated server never
  calls `MinecraftServer.tickServer` (found testing: an empty "where the tick went").
- `Sampler`: one thread, a volatile read per loop every 10 ms; stacks only past 100 ms into a unit.
- Entity time: two `nanoTime` per `ServerLevel.tickNonPassenger`, by type. Packets: counted by type at
  `ServerCommonPacketListenerImpl.send`.
- Crashes: `CrashReport.saveToFile` (server, watchdog and client all save through it).

## Dev only

`/ocdiagtest stall <ms>` (a busy wait in a task between ticks) and `/ocdiagtest crash` (throws on the next tick: a command's
own exception is caught by the command system), registered only with `-Dovercraft.dev=true`.

`/ocdiagtest noflight true` makes the integrated server answer `allowFlight()` false (`AllowFlightDevMixin`), as a
dedicated server with `allow-flight=false`: Minecraft's "floating too long" kick (more than 80 ticks in open air without
falling 0.03125 a tick, with only air within 0.55 below) can then be reproduced in single player, where it never happens
otherwise. `/ocdiagtest floatfix false` switches off hero mode's clearing of that count (#188) to show the fix is what
stops it. A `FLOAT` line in the day log names a hero who stayed up 4 s.

## What it found on its first runs (2026-12-05)

- Joining a world: the server stalls 300-500 ms and the client freezes 2-3 s, mostly first-time class loading plus file
  reads (`HeroState.<init>`, `OvercraftClient` END_CLIENT_TICK lambda, `HudDraw.image`): dev runs load classes from loose
  files; to measure again on the real jar.
- The 2026-12-01 speedrun's logs (before this existed): the watchdog crash at 20:47:18 was a chest's exploration-map loot
  searching for a structure while the region file IO worker was writing (`StructureCheck.tryLoadFromStorage` join); the
  server had 1.5 GB of heap with 7 players (1.17 GB used). Two stalls of 23 s and 12 s with no cause in the log. 10 kicks for
  "floating too long" (hero movement on a server without allow-flight). The 2026-11-15 "crashes" were a port already in use.

## Memory, chunk counts and the disk (0.3.146, #195 and #201)

- **Loaded chunks aren't simulated chunks.** One player at view distance 10 holds 47 x 47 = 2,209: 625 whole, 441 of those running
  mobs, and a half-made ring round them that Minecraft's generation needs. Four players apart: 8,836 (2,500 whole, 1,764 running
  mobs), the same in plain Minecraft without the mod (measured side by side). So the heartbeat says "8836 (2500 full) chunks".
- **What can fill the heap is chunks waiting to be saved**: about 58 KB each in `IOWorker.pendingWrites`, with no limit. 12,102 of
  them were 700 MB in a four-player soak. The heartbeat's `disk:` part counts them.
- **Measure saving on a known disk.** E: here is a USB hard drive (WD Game Drive, exFAT). It writes 600 to 1,000 region chunks a second
  fresh and 40 to 300 after minutes of steady writing, so a soak there piles up saves after about 6 minutes, with the
  recorder on or off. Two runs compared on it must start equally rested, or throw the saves away (the bench's `BENCH_NODISK=1`) when
  looking for a leak.
- `/ocdiagtest slowdisk <ms>`, `diskwait true` (Minecraft's own way), `stoprace`, `stopguard`: dev only, for the stop and the disk.
- **Played for 0.3.146 (2026-12-10).** Memory after a full collection over a 20-minute soak (four players apart, every hero, 117 fights,
  recordings on, saves thrown away): 1,638, 1,745, 1,734, 1,737 MB: level, no leak. A stop with 60 ms added to each write: 3 s, and
  307 s Minecraft's way (`diskwait true`). Play of the Game from a new recording, and a highlight recorded by 0.3.143, both play.
  The pack found in `mods/` as `mystery-mod-assets.zip` with no `OC_ASSET_PACK`. Survival: pick, fight, die, respawn, G, mine, leave, rejoin.
  Not tried: a dedicated server (the owner boots those), a second person, the memory report on a really full heap.
