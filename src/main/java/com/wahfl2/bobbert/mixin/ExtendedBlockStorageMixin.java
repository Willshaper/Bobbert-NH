package com.wahfl2.bobbert.mixin;

import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.EmptyArrays;

/** Cached chunks share their empty light arrays. A section gets its own when its light changes. */
@Mixin(ExtendedBlockStorage.class)
public class ExtendedBlockStorageMixin {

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
}
