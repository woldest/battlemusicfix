# battlemusicfix

A small Forge 1.20.1 Mixin mod that fixes bugs in
[Battle Music](https://www.curseforge.com/minecraft/mc-mods/battlemusic) by
nekotune, plus optional compatibility with
[ReactiveMusic](https://www.curseforge.com/minecraft/mc-mods/reactive-music)
when both are installed together.

This does **not** modify, bundle, or redistribute Battle Music's or
ReactiveMusic's code or assets — it only injects small, targeted patches at
runtime via [Mixin](https://github.com/SpongePowered/Mixin). Both of those
mods are required and must be installed separately.

## What it fixes

### 1. `ConcurrentModificationException` crash (client)

Battle Music's `BattleMusicInstance#tick()` calls
`SoundManager#stop(null, SoundSource.MUSIC)` every tick. That call is itself
invoked from *inside* vanilla `SoundEngine#tick()`'s iteration over its list
of active sounds — the reentrant `stop()` call mutates the very list that's
mid-iteration, which throws `ConcurrentModificationException`, most reliably
when another `MUSIC`-category sound starts or stops in the same tick.

Same underlying crash, unfixed as of this writing:
[Neko2n/mc-battle-music#20](https://github.com/Neko2n/mc-battle-music/issues/20).

**Fix:** defer the `stop()` call via `Minecraft#execute(Runnable)`, so it
runs after the current `SoundEngine` iteration has finished instead of
during it.

### 2. Cross-thread race in `BattleMusic$ForgeEvents#onLevelTick`

That handler has no `event.level.isClientSide()` guard. In integrated
singleplayer, Forge fires `TickEvent.LevelTickEvent` once for the
`ClientLevel` (Render thread) **and** once for the `ServerLevel` (a
genuinely separate "Server thread"), so the handler's body — including
`BattleMusicInstance#destroy()` and `SoundManager#queueTickingSound(...)` —
can run from the Server thread while the Render thread is concurrently
iterating the same sound list. This is a second, independent cause of the
same crash, on top of (1).

**Fix:** cancel the event when it didn't fire for the client level.

## Optional: ReactiveMusic compatibility

If [ReactiveMusic](https://www.curseforge.com/minecraft/mc-mods/reactive-music)
is also installed, two more mixins keep it from talking over Battle Music:

- **Duck tracking.** ReactiveMusic only ducks its own music for sounds it's
  been told about via `ReactiveMusic.trackSoundMuteMusic(...)`. Relying on a
  one-shot registration is fragile, because Battle Music silently recreates
  its `BattleMusicInstance` whenever `SoundManager#isActive(...)` reports
  false for even one tick (common for long/streamed tracks) — the old,
  now-stopped instance gets evicted from ReactiveMusic's tracked list and
  nothing re-registers the new one. This mod re-registers on every
  `BattleMusicInstance#tick()` instead of once; `trackSoundMuteMusic`
  de-duplicates by instance identity, so this is cheap.
- **`BOSS` event override.** ReactiveMusic's bundled songpack has a `BOSS`
  entry with `forceStartMusicOnValid: true`, driven purely by whether a
  vanilla boss bar is visible — completely independent of, and immune to,
  the duck system. This mod forces that entry back to `false` while
  `BattleMusic.playing != null`, so ReactiveMusic's own combat tracks don't
  force-start over whatever Battle Music is already playing for the same
  fight.

These two are gated by a `IMixinConfigPlugin` that checks for
ReactiveMusic's classes via a resource lookup (**not** `Class.forName`,
which would load — and thus break Mixin's transform of — the target class
too early) before attempting to apply. The mod works fine with just Battle
Music installed and ReactiveMusic absent.

## Building

You need your own local copies of the mod jars to compile against (not
included, not committed — see `.gitignore`):

```
libs/battlemusic-1.20.1-1.2.2.jar
libs/reactivemusic-1.3.5.jar
```

Then:

```
./gradlew build
```

Output lands in `build/libs/`.

## Related

Part of a small set of Forge 1.20.1 mixin/coremod fixes for the same
modpack, published the same way (AI-assisted, decompiled-read, human
build+verify):

- [travelfix-cataclysm-compat](http://localhost:3300/Illya_Chepehin/travelfix-cataclysm-compat) — T.O Magic 'n Extras vs Cataclysm 3.17+ API breakage
- [bsm-epicfight-compat](http://localhost:3300/Illya_Chepehin/bsm-epicfight-compat) — Epic Fight - Better Skill Menu vs modern Epic Fight

## License

MIT (this repository's own code). Battle Music is CC-BY-4.0; ReactiveMusic
has its own license — check their pages before redistributing anything
beyond this patch.

## How this was made

This mod's code was written with AI assistance (an agentic coding
workflow) from a decompiled read of both jars, then built, deployed, and
verified in-game by a human before being published here. If something
doesn't work as described, please open an issue.
