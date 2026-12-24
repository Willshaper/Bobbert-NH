package com.wahfl2.bobbert.mixin.late;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.wahfl2.bobbert.chunk.FakeChunkManager;

/** The map drew cached chunks when they were real. Scanning all of them again would cost a lot and change nothing. */
@Pseudo
@Mixin(targets = "WayFarMap.client.map.ChunkScanner", remap = false)
public class WayfarersMapMixin {

    @Inject(method = "isChunkReady", at = @At("HEAD"), cancellable = true)
    private static void bobbert$skipCachedChunks(World world, int chunkX, int chunkZ,
        CallbackInfoReturnable<Boolean> cir) {
        if (FakeChunkManager.isShown(chunkX, chunkZ)) cir.setReturnValue(false);
    }
}
