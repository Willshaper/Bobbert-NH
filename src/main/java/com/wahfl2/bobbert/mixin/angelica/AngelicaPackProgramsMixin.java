package com.wahfl2.bobbert.mixin.angelica;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.embeddedt.embeddium.impl.gl.shader.GlProgram;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.compat.angelica.PackTerrain;

import net.coderbot.iris.celeritas.CeleritasTerrainPipeline;
import net.coderbot.iris.celeritas.IrisCeleritasChunkProgramOverrides;
import net.coderbot.iris.celeritas.IrisTerrainPass;
import net.coderbot.iris.pipeline.transform.PatchShaderType;

@Mixin(value = IrisCeleritasChunkProgramOverrides.class, remap = false)
public abstract class AngelicaPackProgramsMixin {

    @Shadow
    @Final
    private EnumMap<IrisTerrainPass, GlProgram<?>> programs;

    @Unique
    private GlProgram<?> bobbert$depthProgram;

    @Shadow
    public abstract void deleteShaders();

    @WrapMethod(
        method = "createShaders(Lnet/coderbot/iris/celeritas/CeleritasTerrainPipeline;Ljava/util/function/Function;)V")
    private void bobbert$changeShaders(CeleritasTerrainPipeline pipeline,
        Function<IrisTerrainPass, GlProgram<?>> create, Operation<Void> original) {
        PackTerrain.updateSettings();
        if (pipeline == null) {
            original.call(pipeline, create);
            return;
        }
        Map<IrisTerrainPass, Map<PatchShaderType, Optional<String>>> old = PackTerrain.change(pipeline);
        try {
            original.call(pipeline, create);
            if (programs.get(IrisTerrainPass.GBUFFER_CUTOUT) != null && PackTerrain.useDepthShader(pipeline)) {
                bobbert$depthProgram = create.apply(IrisTerrainPass.GBUFFER_CUTOUT);
                PackTerrain.setHasDepthProgram(bobbert$depthProgram != null);
            }
        } catch (RuntimeException e) {
            Bobbert.LOG.warn("The terrain of this shader pack cannot be made faster", e);
            deleteShaders();
            PackTerrain.restore(pipeline, old);
            original.call(pipeline, create);
        } finally {
            PackTerrain.restore(pipeline, old);
        }
    }

    @Inject(method = "deleteShaders", at = @At("HEAD"))
    private void bobbert$deleteDepthProgram(CallbackInfo ci) {
        if (bobbert$depthProgram != null) bobbert$depthProgram.delete();
        bobbert$depthProgram = null;
        PackTerrain.setHasDepthProgram(false);
    }

    @Inject(method = "getProgramOverride", at = @At("HEAD"), cancellable = true)
    private void bobbert$useDepthProgram(TerrainRenderPass pass, RenderPassConfiguration<?> configuration,
        CallbackInfoReturnable<GlProgram<?>> cir) {
        if (PackTerrain.getPart() == PackTerrain.Part.DEPTH) {
            cir.setReturnValue(bobbert$depthProgram);
        } else if (PackTerrain.getPart() == PackTerrain.Part.EVERYTHING && PackTerrain.isOutdated()) {
            deleteShaders();
        }
    }
}
