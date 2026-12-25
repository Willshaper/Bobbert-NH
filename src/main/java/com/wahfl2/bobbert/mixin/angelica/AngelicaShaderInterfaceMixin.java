package com.wahfl2.bobbert.mixin.angelica;

import javax.annotation.Nullable;

import org.embeddedt.embeddium.impl.gl.shader.uniform.GlUniformFloat;
import org.embeddedt.embeddium.impl.gl.shader.uniform.GlUniformFloat4v;
import org.embeddedt.embeddium.impl.render.chunk.shader.DefaultChunkShaderInterface;
import org.embeddedt.embeddium.impl.gl.shader.ShaderBindingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;
import com.wahfl2.bobbert.client.DistanceSteadier;
import com.wahfl2.bobbert.client.TerrainShader;

/** Sets what {@link AngelicaShaderLoaderMixin} adds. */
@Mixin(value = DefaultChunkShaderInterface.class, remap = false)
public class AngelicaShaderInterfaceMixin {

    @Unique
    private @Nullable GlUniformFloat4v bobbert$shift, bobbert$fade;
    @Unique
    private @Nullable GlUniformFloat bobbert$frame;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bobbert$findShift(CallbackInfo ci, @Local(argsOnly = true) ShaderBindingContext context) {
        bobbert$shift = context.bindUniformIfPresent(TerrainShader.SHIFT, GlUniformFloat4v::new);
        bobbert$fade = context.bindUniformIfPresent(TerrainShader.FADE, GlUniformFloat4v::new);
        bobbert$frame = context.bindUniformIfPresent(TerrainShader.FRAME, GlUniformFloat::new);
    }

    @Inject(method = "setupState", at = @At("RETURN"))
    private void bobbert$setShift(CallbackInfo ci) {
        if (bobbert$shift != null) bobbert$shift.set(DistanceSteadier.getShift());
        if (bobbert$fade != null) bobbert$fade.set(TerrainShader.getFade());
        if (bobbert$frame != null) bobbert$frame.setFloat(TerrainShader.getFrame());
    }
}
