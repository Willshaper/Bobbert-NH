package com.wahfl2.bobbert.mixin;

import java.util.Queue;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wahfl2.bobbert.chunk.ChunkSpreader;

/** The integrated server uses this class too, on its own thread, so everything here checks which side it is on. */
@Mixin(NetworkManager.class)
public class NetworkManagerMixin {

    @Final
    @Shadow
    private Queue<Packet> receivedPacketsQueue;

    @Shadow
    private INetHandler netHandler;

    @Inject(method = "processReceivedPackets", at = @At("HEAD"))
    private void bobbert$finishChunks(CallbackInfo ci) {
        if (netHandler instanceof NetHandlerPlayClient) ChunkSpreader.finish();
    }

    @WrapOperation(
        method = "processReceivedPackets",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/Packet;processPacket(Lnet/minecraft/network/INetHandler;)V"))
    private void bobbert$spreadChunks(Packet packet, INetHandler handler, Operation<Void> original) {
        if (!ChunkSpreader.start(packet, receivedPacketsQueue, handler)) original.call(packet, handler);
    }

    @ModifyExpressionValue(
        method = "processReceivedPackets",
        at = @At(value = "INVOKE", target = "Ljava/util/Queue;isEmpty()Z", remap = false))
    private boolean bobbert$waitForChunks(boolean empty) {
        return empty || netHandler instanceof NetHandlerPlayClient && ChunkSpreader.isActive();
    }
}
