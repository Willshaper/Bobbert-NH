package com.wahfl2.bobbert.mixin;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.wahfl2.bobbert.chunk.FakeChunkManager;

@Mixin(NetHandlerPlayClient.class)
public class NetHandlerPlayClientMixin {

    /** Every new chunk redraws itself and the 8 around it. There is no need when it was already shown. */
    @WrapWithCondition(
        method = { "handleChunkData", "handleMapChunkBulk" },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;markBlockRangeForRenderUpdate(IIIIII)V"))
    private boolean bobbert$keepMesh(WorldClient world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return !FakeChunkManager.isReplacingFake(x1 >> 4, z1 >> 4);
    }
}
