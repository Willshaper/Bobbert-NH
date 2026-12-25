package com.wahfl2.bobbert.mixin;

import net.minecraft.client.renderer.EntityRenderer;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wahfl2.bobbert.RenderDistance;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @Shadow
    private float farPlaneDistance;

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

    /**
     * The sky is a flat square around the player, and only fog hides where it ends. At the end of the method, because
     * other mods change the fog in its event.
     */
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void bobbert$limitSkyFog(int part, float partialTicks, CallbackInfo ci) {
        if (part >= 0 || farPlaneDistance <= RenderDistance.limitBlocks(farPlaneDistance)) return;
        float end = GL11.glGetFloat(GL11.GL_FOG_END);
        GL11.glFogf(GL11.GL_FOG_END, RenderDistance.limitBlocks(end));
    }
}
