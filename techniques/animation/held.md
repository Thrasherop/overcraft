# Slept, knocked down, stunned: showing it

Up: [the map](../README.md). Builds on [additive clips](additive_clips.md) and [measured bodies](../minecraft/pvp_latency.md). From #203 (2026-12-11).

- **The server says when, every client draws the same.** `hero/Held` (synced, `HeroManager.HELD`) carries the times of the fall, the lying and the get-up in game
  time; the lengths are the crowd-control script's (224E): a fall of 1.13 s, a get-up of 1 s (0.5 s woken by a hit), a knock-down's at most half of it each.
- **The clips go by several names.** Third person: `knockdown_start` / `knockdown` / `knockdown_getup`; Kiriko and Lucio call the whole fall `knockdown`. First person:
  most are additive, some under plain names. `HeldLook.additive` tells them apart by where the **fall's first frame** puts the Camera bone (0, or its place).
  Asking the clip being played failed while lying: there the bone is far from 0 either way, and Ana's rifle went through her face.
- **The view that drops is the first-person clip's Camera bone**, from its own first frame, laid on the player's eyes. For those without a clip (Kiriko, Lucio,
  Minecraft mode) Cassidy's curve is copied as a table and the hands are simply lowered.
- **A shared clip doesn't know a hero's props.** Kiriko's kunai and paper hang on bones the shared fall doesn't key, so they were carried 1.5 m behind her: hidden while she's down.
- **Measure a lying body lengthwise.** `tools/hero_boxes.py` slices a standing body by height; lying, such a slab is as long as the body and swallowed the head (side-on head shots
  were body shots). "down" is sliced from head to foot, and each slice into its separate parts, or the gap between the head and a flung-out arm is solid.
- **Whatever aims by itself must ask `HeroBoxes.middle` / `up`**, not a share of the standing height: turrets, torpedoes, ofuda, Deadeye.
- Trying it: `bot hold <name|me|mobs|bots|all> <sleep|stun|knockdown> <s>` in `tools/dev.py`, `/ocdiagtest heldlook false` for the old look, `pvp aim head|middle|mobhead|mobmiddle`
  with `pvp start` / `stop` for shots on it.
