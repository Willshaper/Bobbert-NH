package com.wahfl2.bobbert.mixin.late;

import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.wahfl2.bobbert.chunk.ArrivingChunk;

/** Looks for its water in every block of every chunk that comes in. */
@Pseudo
@Mixin(targets = "com.sinthoras.hydroenergy.client.light.HELightChunk", remap = false)
public class HydroEnergyMixin {

    @Inject(method = "parseChunk", at = @At("HEAD"), cancellable = true)
    private void bobbert$skipWithoutWater(Chunk chunk, CallbackInfo ci) {
        if (ArrivingChunk.hasNoDamWater(chunk)) ci.cancel();
    }
}
