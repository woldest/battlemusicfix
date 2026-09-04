package com.claudefix.battlemusicfix.mixin;

import circuitlord.reactivemusic.ReactiveMusic;
import com.nekotune.battlemusic.BattleMusicInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes a java.util.ConcurrentModificationException crash in Battle Music
 * (com.nekotune.battlemusic, versions up to at least 1.2.2).
 *
 * Root cause: BattleMusicInstance.tick() calls
 * SoundManager.stop(null, SoundSource.MUSIC) on every tick. That call is
 * itself invoked by vanilla's SoundEngine.tick() while it is iterating its
 * internal list of currently-ticking sounds (BattleMusicInstance is one of
 * them). SoundManager.stop(...) mutates that same list, so the reentrant
 * call corrupts the iterator mid-loop -> ConcurrentModificationException,
 * most reliably when another MUSIC-category sound is starting/stopping in
 * the same tick (e.g. approaching a boss/structure that also nudges vanilla
 * or another mod's music).
 *
 * Fix: defer the stop() call via Minecraft#execute(Runnable), which queues
 * it to run on the render thread's main task queue right after the current
 * tick/render pass finishes - i.e. after SoundEngine's iteration has
 * already completed, so there is no more reentrancy.
 *
 * See: https://github.com/Neko2n/mc-battle-music/issues/20
 *
 * Second fix bundled here: BattleMusic.onLevelTick re-creates a brand new
 * BattleMusicInstance any time SoundManager.isActive(playing) reports
 * false for even a single tick (streamed/looping music can flicker this
 * transiently). ReactiveMusicCompatMixin's SoundManager#play hook only
 * registers the *first* instance with ReactiveMusic.trackSoundMuteMusic;
 * once BattleMusic silently swaps in a new instance, the old (now
 * unplaying) one gets evicted from ReactiveMusic's tracked list and
 * nothing re-registers the new one until it happens to trigger play()
 * again - in practice this let ReactiveMusic's own music fade back in on
 * top of Battle Music after roughly a minute. Re-registering on every
 * BattleMusicInstance#tick (which runs every tick regardless of whether
 * this is a fresh instance) closes that gap - ReactiveMusic.trackSoundMuteMusic
 * de-duplicates by instance identity, so calling it every tick is cheap
 * and safe.
 */
@Mixin(BattleMusicInstance.class)
public abstract class BattleMusicInstanceMixin {

    private static final boolean REACTIVE_MUSIC_LOADED = ModList.get().isLoaded("reactivemusic");

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundManager;stop(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/sounds/SoundSource;)V"
            )
    )
    private void battlemusicfix$deferStopMusic(SoundManager soundManager, ResourceLocation location, SoundSource source) {
        Minecraft.getInstance().execute(() -> soundManager.stop(location, source));
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void battlemusicfix$reTrackForReactiveMusic(CallbackInfo ci) {
        if (REACTIVE_MUSIC_LOADED) {
            ReactiveMusic.trackSoundMuteMusic((SoundInstance) (Object) this, true);
        }
    }
}
