package com.wahfl2.bobbert.mixin;

import net.minecraft.client.renderer.EntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wahfl2.bobbert.RenderDistance;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    /** The fog gets brighter with the distance, without a limit: at 64 chunks it would glow at night. */
    @ModifyExpressionValue(
        method = { "updateRenderer", "updateFogColor" },
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/settings/GameSettings;renderDistanceChunks:I",
            ordinal = 0))
    private int bobbert$limitFogColor(int distance) {
        return RenderDistance.limit(distance);
    }
}
