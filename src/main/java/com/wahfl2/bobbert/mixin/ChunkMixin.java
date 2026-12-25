package com.wahfl2.bobbert.mixin;

import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.ArrivingChunk;

/** Before the mixin of Angelica, which gets the changed sections. */
@Mixin(value = Chunk.class, priority = 500)
public class ChunkMixin {

    @Inject(method = "fillChunk", at = @At("HEAD"))
    private void bobbert$startCounting(byte[] data, int sections, int upperBits, boolean complete, CallbackInfo ci) {
        ArrivingChunk.start((Chunk) (Object) this);
    }

    @ModifyVariable(method = "fillChunk", at = @At("RETURN"), argsOnly = true, ordinal = 0)
    private int bobbert$onlyWithTiles(int sections) {
        return ArrivingChunk.finish(sections);
    }
}
