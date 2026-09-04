package com.claudefix.battlemusicfix;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Lets us ship a mixin that targets circuitlord.reactivemusic.SongPicker
 * (ReactiveMusicBossOverrideMixin) without hard-crashing on people who
 * only have Battle Music installed and not ReactiveMusic. Mixin resolves
 * @Mixin target classes at apply time regardless of any runtime
 * ModList.isLoaded() guard inside the mixin's own methods, so the gate has
 * to happen here, before Mixin ever tries to load the target class.
 *
 * Uses a plain resource lookup (not Class.forName, not ModList) because
 * config plugins run very early - the target's .class file is already on
 * the classloader's classpath by then, but actually loading/defining the
 * class this early is exactly what must be avoided (see classExists()).
 */
public class BattleMusicFixMixinPlugin implements IMixinConfigPlugin {

    /**
     * Checks whether a class is present WITHOUT loading/defining it - using
     * Class.forName here (even with initialize=false) still causes the
     * classloader to load and define the class, which is exactly what
     * broke this the first time around: Mixin detected SongPicker as
     * "loaded too early" because our own presence-check loaded it before
     * Mixin's transformer got a chance to. Checking for the backing
     * .class resource instead never touches the classloader's defineClass
     * path, so the target class stays untouched until Mixin itself loads
     * and transforms it.
     */
    private static boolean classExists(String name) {
        String resource = name.replace('.', '/') + ".class";
        return BattleMusicFixMixinPlugin.class.getClassLoader().getResource(resource) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("ReactiveMusicCompatMixin")
                || mixinClassName.endsWith("ReactiveMusicBossOverrideMixin")) {
            return classExists("circuitlord.reactivemusic.ReactiveMusic")
                    && classExists("circuitlord.reactivemusic.SongPicker");
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
