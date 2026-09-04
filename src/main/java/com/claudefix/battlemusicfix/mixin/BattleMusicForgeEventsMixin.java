package com.claudefix.battlemusicfix.mixin;

import com.nekotune.battlemusic.BattleMusic;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Second, more fundamental bug behind the same crash family as
 * BattleMusicInstanceMixin: BattleMusic$ForgeEvents.onLevelTick is
 * registered on the global Forge event bus with no
 * event.level.isClientSide() check.
 *
 * In integrated singleplayer, Forge fires TickEvent.LevelTickEvent once
 * for the ClientLevel (on the Render thread) AND once for the ServerLevel
 * (on the "Server thread" - a genuinely separate OS thread even in
 * singleplayer). BattleMusic's handler runs its full body - including
 * BattleMusicInstance.destroy() (-> SoundManager.stop(SoundInstance)) and
 * SoundManager.queueTickingSound(...) - on BOTH invocations. That means
 * the client-only SoundEngine instance list can be mutated from the
 * Server thread at the same moment the Render thread is iterating it in
 * SoundEngine.tick(), a genuine cross-thread race distinct from (and not
 * fixed by) the single-threaded reentrancy in BattleMusicInstanceMixin.
 *
 * Fix: cancel the handler outright whenever it fires for a non-client
 * level, exactly like a normal `if (event.level.isClientSide())` guard
 * would.
 */
@Mixin(BattleMusic.ForgeEvents.class)
public abstract class BattleMusicForgeEventsMixin {

    @Inject(method = "onLevelTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void battlemusicfix$onlyRunOnClientLevel(TickEvent.LevelTickEvent event, CallbackInfo ci) {
        if (!event.level.isClientSide()) {
            ci.cancel();
        }
    }
}
