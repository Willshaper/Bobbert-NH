package com.wahfl2.bobbert.mixin;

import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.ArrivingChunk;
import com.wahfl2.bobbert.chunk.EmptyArrays;
import com.wahfl2.bobbert.chunk.FakeChunkStorage;
import com.wahfl2.bobbert.ext.SectionExt;

/**
 * Cached chunks share their empty light arrays. A section gets its own when its light changes. Blocks are
 * counted together with other things that need a look at all of them.
 */
@Mixin(ExtendedBlockStorage.class)
public class ExtendedBlockStorageMixin implements SectionExt {

    @Shadow
    private int blockRefCount;
    @Shadow
    private int tickRefCount;

    @Shadow
    private NibbleArray blocklightArray;
    @Shadow
    private NibbleArray skylightArray;

    @Inject(method = "setExtBlocklightValue", at = @At("HEAD"))
    private void bobbert$ownBlocklight(int x, int y, int z, int value, CallbackInfo ci) {
        if (EmptyArrays.isShared(blocklightArray)) blocklightArray = new NibbleArray(4096, 4);
    }

    @Inject(method = "setExtSkylightValue", at = @At("HEAD"))
    private void bobbert$ownSkylight(int x, int y, int z, int value, CallbackInfo ci) {
        if (EmptyArrays.isShared(skylightArray)) skylightArray = new NibbleArray(4096, 4);
    }

    @Override
    public void bobbert$setBlockCount(int count, int ticking) {
        blockRefCount = count;
        tickRefCount = ticking;
    }

    @Inject(method = "removeInvalidBlocks", at = @At("HEAD"), cancellable = true)
    private void bobbert$countOnce(CallbackInfo ci) {
        if (FakeChunkStorage.isReading() || ArrivingChunk.count((ExtendedBlockStorage) (Object) this)) ci.cancel();
    }
}
