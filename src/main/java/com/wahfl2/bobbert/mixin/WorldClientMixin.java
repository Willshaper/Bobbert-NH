package com.wahfl2.bobbert.mixin;

import net.minecraft.client.multiplayer.WorldClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.wahfl2.bobbert.RenderDistance;
import com.wahfl2.bobbert.chunk.FakeChunkManager;

@Mixin(WorldClient.class)
public class WorldClientMixin {

    /** Runs right after the tile entities ticked. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void bobbert$afterTileEntities(CallbackInfo ci) {
        FakeChunkManager.reviveTileEntities();
        FakeChunkManager.tickParticleGenerators();
    }

    /** The game goes through all chunks in this distance every tick. The cached ones have no use for that. */
    @ModifyReturnValue(method = "func_152379_p", at = @At("RETURN"))
    private int bobbert$limitTicked(int distance) {
        return RenderDistance.limit(distance);
    }

    /** An unloaded chunk that stays visible looks the same as before, so there is nothing to redraw. */
    @WrapWithCondition(
        method = "doPreChunk",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;markBlockRangeForRenderUpdate(IIIIII)V"))
    private boolean bobbert$keepMesh(WorldClient world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return !FakeChunkManager.isShown(x1 >> 4, z1 >> 4);
    }
}
