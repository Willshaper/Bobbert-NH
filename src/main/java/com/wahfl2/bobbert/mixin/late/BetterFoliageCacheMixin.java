package com.wahfl2.bobbert.mixin.late;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * All threads that build terrain use this map at once, but Better Foliage does not always lock it. That can crash the
 * game, most likely when a lot of terrain appears.
 */
@Pseudo
@Mixin(targets = "mods.betterfoliage.config.blockfilters.BlockFilterSet", remap = false)
public class BetterFoliageCacheMixin {

    @Shadow
    @Final
    @Mutable
    private Map<Long, Boolean> blockCache;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bobbert$useThreadSafeMap(CallbackInfo ci) {
        blockCache = new ConcurrentHashMap<>();
    }
}
