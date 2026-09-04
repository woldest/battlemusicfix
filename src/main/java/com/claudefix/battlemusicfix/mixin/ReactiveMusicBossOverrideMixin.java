package com.claudefix.battlemusicfix.mixin;

import circuitlord.reactivemusic.SongPicker;
import circuitlord.reactivemusic.SongpackEventType;
import com.nekotune.battlemusic.BattleMusic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The real cause of ReactiveMusic overlapping Battle Music isn't the duck
 * system at all - ReactiveMusic's bundled songpack has a dedicated "BOSS"
 * event ("musicpack/ReactiveMusic.yaml": events: ["BOSS"],
 * forceStartMusicOnValid: true, forceStopMusicOnChanged: true) that force-
 * starts its own combat tracks ("LastStand"/"Ruthless") whenever a vanilla
 * boss bar is visible - completely independent of and immune to the duck
 * percentage, since "force" is exactly what it says. Fighting the Ender
 * Dragon always shows a boss bar, so this always eventually fires.
 *
 * SongPicker.tickEventMap() (public static) recomputes
 * SongPicker.songpackEventMap (also public static) once per tick, setting
 * BOSS = <a boss bar is present>. We inject at TAIL - after that
 * computation - and force it back to false whenever Battle Music currently
 * owns the music (BattleMusic.playing != null), so ReactiveMusic's own
 * BOSS entry never gets to see a valid trigger while Battle Music is
 * already playing something for that same fight.
 */
@Mixin(SongPicker.class)
public abstract class ReactiveMusicBossOverrideMixin {

    @Inject(method = "tickEventMap", at = @At("TAIL"), remap = false)
    private static void battlemusicfix$suppressBossEventWhileBattleMusicPlays(CallbackInfo ci) {
        if (BattleMusic.playing != null) {
            SongPicker.songpackEventMap.put(SongpackEventType.BOSS, false);
        }
    }
}
