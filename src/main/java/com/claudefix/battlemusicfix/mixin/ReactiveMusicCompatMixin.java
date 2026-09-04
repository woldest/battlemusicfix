package com.claudefix.battlemusicfix.mixin;

import circuitlord.reactivemusic.ReactiveMusic;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces ReactiveMusic's fragile config-based "soundsMuteMusic" substring
 * matching (which matches SoundInstance path against a list of literal
 * strings, and can false-positive on vanilla sounds like
 * entity.enderman.stare/entity.ghast.scream/block.cauldron.fill, or miss
 * legitimate ones entirely - e.g. the "enderman" track is actually the
 * Ender Dragon's theme) with a precise, name-collision-proof check: any
 * sound whose resource location namespace is "battlemusic" is reported to
 * ReactiveMusic directly, regardless of its path.
 *
 * Soft dependency: only touches ReactiveMusic's API when it's actually
 * loaded, so this mixin is harmless if ReactiveMusic is absent.
 */
@Mixin(SoundManager.class)
public abstract class ReactiveMusicCompatMixin {

    private static final boolean REACTIVE_MUSIC_LOADED = ModList.get().isLoaded("reactivemusic");

    @Inject(method = "play", at = @At("HEAD"))
    private void battlemusicfix$notifyReactiveMusicOfBattleMusic(SoundInstance pSoundInstance, CallbackInfo ci) {
        if (REACTIVE_MUSIC_LOADED && "battlemusic".equals(pSoundInstance.getLocation().getNamespace())) {
            ReactiveMusic.trackSoundMuteMusic(pSoundInstance, true);
        }
    }
}
