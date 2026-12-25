package com.wahfl2.bobbert.mixin.angelica;

import org.embeddedt.embeddium.impl.render.chunk.compile.executor.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wahfl2.bobbert.BobbertConfig;

/** Angelica gives each of its threads only two sections per frame, so they can run out of work before the next one. */
@Mixin(value = ChunkBuilder.class, remap = false)
public class AngelicaChunkBuilderMixin {

    @ModifyReturnValue(method = "getSchedulingFloor", at = @At("RETURN"))
    private int bobbert$queueMore(int sections) {
        return sections * BobbertConfig.terrainSpeed;
    }
}
