package com.wahfl2.bobbert.mixin.angelica;

import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.render.chunk.ChunkRenderMatrices;
import org.embeddedt.embeddium.impl.render.chunk.DefaultChunkRenderer;
import org.embeddedt.embeddium.impl.render.chunk.lists.ChunkRenderListIterable;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.render.viewport.CameraTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.wahfl2.bobbert.compat.ShaderPackCompat;
import com.wahfl2.bobbert.compat.angelica.DrawOrder;
import com.wahfl2.bobbert.compat.angelica.PackTerrain;

import net.coderbot.iris.celeritas.IrisTerrainPass;
import net.coderbot.iris.shadows.ShadowRenderingState;

@Mixin(value = DefaultChunkRenderer.class, remap = false)
public class AngelicaChunkRendererMixin {

    @WrapMethod(method = "render")
    private void bobbert$drawDepthFirst(ChunkRenderMatrices matrices, CommandList commands,
        ChunkRenderListIterable lists, TerrainRenderPass pass, CameraTransform occlusionCamera, CameraTransform camera,
        Operation<Void> original) {
        if (PackTerrain.hasDepthProgram() && ShaderPackCompat.isActive()
            && !ShadowRenderingState.areShadowsCurrentlyBeingRendered()
            && IrisTerrainPass.fromTerrainPass(pass, false) == IrisTerrainPass.GBUFFER_CUTOUT) {
            try {
                if (DrawOrder.begin()) {
                    PackTerrain.setPart(PackTerrain.Part.DEPTH);
                    original.call(matrices, commands, lists, pass, occlusionCamera, camera);
                    PackTerrain.restoreMasks();
                    PackTerrain.setPart(PackTerrain.Part.COLORS);
                }
                original.call(matrices, commands, lists, pass, occlusionCamera, camera);
            } finally {
                PackTerrain.restoreMasks();
                DrawOrder.end();
            }
        } else {
            original.call(matrices, commands, lists, pass, occlusionCamera, camera);
        }
    }

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lorg/embeddedt/embeddium/impl/render/chunk/DefaultChunkRenderer;begin(Lorg/embeddedt/embeddium/impl/render/chunk/terrain/TerrainRenderPass;)V",
            shift = At.Shift.AFTER))
    private void bobbert$setMasks(CallbackInfo ci) {
        PackTerrain.setMasks();
    }
}
