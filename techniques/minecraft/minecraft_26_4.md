# Minecraft 26.4: what changed for the mod (#199, 2026-12-11)

The port from 26.3 to 26.4, on `feature/mc-26.4`: about 60 files. Up: [Techniques](../README.md) · the engine itself:
[minecraft_26](minecraft_26.md) · PvP timing: [pvp_latency](pvp_latency.md) · drawing: [rendering](../rendering/rendering.md)

## How to do the next one
1. Decompile both versions side by side (`gradlew genSources`, unpacked to a folder each) and `diff` the two copies of every method a
   mixin points at. All three mixin configs have `defaultRequire: 1`, so a hook whose target is gone stops the launch; one whose
   target *moved* still applies and does the wrong thing, and only the diff shows it.
2. Compile the server side first, then the client, then launch. Group compile errors by missing symbol: a few renames make most of them.
3. Run the same script on both versions, one client at a time, and compare numbers, not impressions. A check only 26.4 has been
   through proves nothing: PvP first read 45/120 on 26.4, and 26.3 read the same, because the test shot unscoped.
4. Trace motion tick by tick (`dev.py "trace start"` ... `trace`). End distances said only "further"; the trace said why.

## What bit
- **Commands must use Minecraft's own argument classes** (`net.minecraft.commands.arguments.StringArgument`, `IntegerArgument`,
  `BooleanArgument`), not Brigadier's. It compiles with Brigadier's, and then *no world can be joined* ("Invalid argument type: string()").
- **A blast's push reaches a player once, not twice.** 26.3 sent it in the explosion packet, and a tick later the server's copy of their
  speed, slowed by a tick of ground friction, replaced it (a player who was hurt has `syncVelocity`). 26.4 sends
  `ClientboundAddEntityMotionPacket` and the server's copy is unslowed. Minecraft's own movement ends up the same; ours, with almost no
  drag in the air, carried a hero 3.3 blocks from a creeper, not 1.1 to 2.0. `ServerExplosionMixin` takes that tick of friction off, for a
  hero it hurt only: a wind charge hurts no one and never had the second copy. Ordinary hits (`LivingEntity.knockback`) trace the same.
- **`hitPlayers` is gone** from `ServerExplosion`; one hook on the single `Vec3.scale` in `hurtEntities` covers every push.
- **New keys can clash with ours.** 26.4 adds "repeat recipe or trade" on R, as Reload. It only listens in an open window, so it isn't
  counted as a clash (`HeroControls.windowOnly`). Diff the `new KeyMapping(` lines of `Options` at every upgrade.
- **An entity in a window turns only toward the real mouse** (`EntityPortraitWidget`) and is centred on its eyes: `Portrait` is 26.3's way.
- **Interface sounds take holders** (`UiSound`), and **our pipelines must be added to the list compiled at load** (`RenderPipelinesMixin`).
- **Textures made in code** aren't freed by Minecraft's `ExternalTextureProvider`: `HeroTexture` frees its own.
- **Slots go by what the pointer is over.** The harness needs `hover x y`, a frame, then `screenclick x y`.

## Harness traps (both versions)
- Singleplayer has no `save-all`; killing the client loses the player's items since the last save. Leave through the menu.
- `hero <id>` follows the game's rule (near your bed only); `cmd changehero <id>` works anywhere.
- `requested post effect does not exist: minecraft:end_of_frame` in the log is Minecraft's own.
- A 26.3 world opens on 26.4 with no upgrade or backup prompt, and can't go back: copy it first.

## The server moves its own copy of each player (found 2026-12-18, #214)
- Players are `MoveSimulationType.AUTHORITATIVE_SIDE_AND_SERVER`: every server tick `LivingEntity.aiStep` runs vanilla `travel` on the
  server's player, then `ServerGamePacketListenerImpl.tick` snaps it back to the client's position (`absSnapTo`). The position is
  thrown away, but **the blocks the copy passed through still act** (`applyEffectsFromBlocks`: lava, fire, cobwebs, pressure plates)
  and its `deltaMovement` persists.
- Anything the client moves by itself (our flight, hovers, glides, climbs) leaves the copy falling: Jetpack Cat hovering 3 m over
  lava burned to death standing still, the copy's fall at -3.14 a tick. `OwMovement.serverCopy` holds a hero's copy to the client's
  own last fall (`getKnownMovement`) before `travel`. To trace such a thing: a mixin on the hurt (`Entity.lavaHurt`, `Player.actuallyHurt`)
  that prints the stack, the position, `getDeltaMovement` and the side; the stack names the copy (`aiStep` → `applyEffectsFromBlocks`).
- **`Entity.equals` is by id**, and in single player the client's player and the server's have the same id: a static `WeakHashMap`
  keyed by player is one entry for both sides. `HeroBody`'s box map was (G in a 1 x 1 hole as Cat skipped the server's change and
  hurt her in the wall for a tick); it now keeps a map per side. Ten other entity-keyed static maps remain to check.
