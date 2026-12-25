package com.wahfl2.bobbert.mixin.angelica;

import org.embeddedt.embeddium.impl.render.shader.ShaderLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.wahfl2.bobbert.client.TerrainShader;

/** Lets distant terrain move by a fraction of a pixel, and distant plants fade out. */
@Mixin(value = ShaderLoader.class, remap = false)
public class AngelicaShaderLoaderMixin {

    @ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"))
    private static String bobbert$change(String source, @Local(argsOnly = true) String name) {
        if (name.endsWith(":blocks/block_layer_opaque.vsh")) return TerrainShader.changeVertex(source);
        if (name.endsWith(":blocks/block_layer_opaque.fsh")) return TerrainShader.changeFragment(source);
        return source;
    }
}
