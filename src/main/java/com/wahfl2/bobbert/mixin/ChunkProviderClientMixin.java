package com.wahfl2.bobbert.mixin;

import javax.annotation.Nullable;

import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.wahfl2.bobbert.chunk.FakeChunkManager;
import com.wahfl2.bobbert.ext.IChunkProviderClient;

@Mixin(ChunkProviderClient.class)
public class ChunkProviderClientMixin implements IChunkProviderClient {

    @Shadow
    private Chunk blankChunk;

    @Unique
    private @Nullable FakeChunkManager chunkbert$ChunkManager;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bobbyInit(World worldIn, CallbackInfo ci) {
        chunkbert$ChunkManager = FakeChunkManager
            .create((WorldClient) worldIn, (ChunkProviderClient) (Object) this);
    }

    @Override
    public @Nullable FakeChunkManager chunkbert$getChunkManager() {
        return chunkbert$ChunkManager;
    }

    @Inject(method = "provideChunk", at = @At("RETURN"), cancellable = true)
    private void bobbyGetChunk(int x, int z, CallbackInfoReturnable<Chunk> ci) {
        if (chunkbert$ChunkManager == null || ci.getReturnValue() != blankChunk) {
            return;
        }

        Chunk chunk = chunkbert$ChunkManager.getChunk(x, z);
        if (chunk != null) {
            ci.setReturnValue(chunk);
        }
    }

    // Covers both chunk packets (single and bulk). Needed even when there is no fake chunk yet, because one may still
    // be loading.
    @Inject(method = "loadChunk", at = @At("HEAD"))
    private void bobbyDropFakeChunk(int x, int z, CallbackInfoReturnable<Chunk> ci) {
        if (chunkbert$ChunkManager != null) {
            chunkbert$ChunkManager.onRealChunkLoading(x, z);
        }
    }

    @Inject(method = "unloadChunk", at = @At("HEAD"))
    private void bobbySaveChunk(int x, int z, CallbackInfo ci) {
        if (chunkbert$ChunkManager != null) {
            chunkbert$ChunkManager.beforeRealChunkUnload(x, z);
        }
    }

    @Inject(method = "unloadChunk", at = @At("RETURN"))
    private void bobbyReplaceChunk(int x, int z, CallbackInfo ci) {
        if (chunkbert$ChunkManager != null) {
            chunkbert$ChunkManager.afterRealChunkUnload(x, z);
        }
    }

    @Inject(method = "makeString", at = @At("RETURN"), cancellable = true)
    private void bobbyDebugString(CallbackInfoReturnable<String> cir) {
        if (chunkbert$ChunkManager != null) {
            cir.setReturnValue(cir.getReturnValue() + " " + chunkbert$ChunkManager.getDebugString());
        }
    }
}
