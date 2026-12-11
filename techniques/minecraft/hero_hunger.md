# Hunger in hero mode

Up: [Techniques](../README.md) · engine: [minecraft_26](minecraft_26.md) · sides: [allies](allies.md). Owner, 2026-12-10, #191 (before it #43).

- `HeroHunger`: a hero's horizontal metres cost Minecraft's sprint rate (0.1 exhaustion, 4 a point), times `overcraft:hero_hunger` (80%).
  Walking costs 0 in Minecraft and heroes never set sprinting, so without this travel is free.
- 3 bars or fewer (food 6, `FoodData.hasEnoughFood`'s line): `HeroHunger.LOCKED`, synced to that player only. `Hack.silenced` answers for it, so a kit that
  respects a hack respects hunger. **New kit: ask `Hack.silenced` wherever an ability starts from a held button, not `press`**; five had missed it.
- The client drops the press in `ClientHero`, before any prediction, and shows the message.
- **Trap:** the client's saturation is stale (Minecraft sends it only with a food or health change). Measure with `data get entity @s foodSaturationLevel`.

Played 2026-12-10 (dev harness keys, world `pvp1`, 110 m runs of 20 s; `h_*`, `c*` in `overcraft_neutral/run/screenshots`):

| Case | Seen |
|---|---|
| 0% / 80% / 300% | 0 / 8.8 / 33.0 exhaustion |
| Minecraft mode, sprinting 112 m | 11.1, as Minecraft's |
| Hunger 255 in hero mode | stops at food 6; message, boxes crossed out |
| Kiriko locked: Suzu, Swift Step, ult pressed | nothing happens, message flashes; kunai still fire (15 to 13) |
| Bread in Minecraft mode, back with G | Suzu works |
| Hunger arriving during Coalescence | it runs its 8 s, then the lock |
| Right button locked: Lucio, Brigitte, D.Va, Jetpack Cat, Sigma, Tracer, Juno | nothing happens |

Not tried: a real mouse, two players, every hero's every key.
