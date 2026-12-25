package com.wahfl2.bobbert.mixin.late;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.ServerId;

/** The server sends this when a player joins. */
@Pseudo
@Mixin(targets = "serverutils.net.MessageSyncData", remap = false)
public class ServerUtilitiesMixin {

    @Shadow
    private UUID universeId;

    @Inject(method = "onMessage", at = @At("HEAD"))
    private void bobbert$rememberServer(CallbackInfo ci) {
        ServerId.set(universeId);
    }
}
