package com.wahfl2.bobbert.mixin.angelica;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizons.angelica.rendering.celeritas.AngelicaChunkBuildContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.wahfl2.bobbert.chunk.DistantFoliage;
import com.wahfl2.bobbert.compat.ShaderPackCompat;
import com.wahfl2.bobbert.ext.BuildContextExt;
import com.wahfl2.bobbert.ext.MaterialExt;
import com.wahfl2.bobbert.ext.SpriteExt;

/** Marks the faces of plants and of what Better Foliage adds, so that the shader can fade them out. */
@Mixin(value = AngelicaChunkBuildContext.class, remap = false)
public class AngelicaBuildContextMixin implements BuildContextExt {

    @Unique
    private boolean bobbert$plant, bobbert$shaderPack;

    @Override
    public void bobbert$setBlock(Block block) {
        bobbert$plant = DistantFoliage.isPlant(block);
        bobbert$shaderPack = ShaderPackCompat.isActive();
    }

    @WrapOperation(
        method = "copyRawBuffer",
        at = @At(
            value = "INVOKE",
            target = "Lorg/embeddedt/embeddium/impl/render/chunk/vertex/builder/ChunkMeshBufferBuilder;push([Lorg/embeddedt/embeddium/impl/render/chunk/vertex/format/ChunkVertexEncoder$Vertex;Lorg/embeddedt/embeddium/impl/render/chunk/terrain/material/Material;)V"))
    private void bobbert$markFading(ChunkMeshBufferBuilder builder, ChunkVertexEncoder.Vertex[] vertices,
        Material material, Operation<Void> original, @Local TextureAtlasSprite sprite) {
        boolean foliage = sprite != null && ((SpriteExt) sprite).bobbert$isBetterFoliage();
        if ((foliage || bobbert$plant) && !bobbert$shaderPack) {
            material = ((MaterialExt) (Object) material).bobbert$getFading(!foliage);
        }
        original.call(builder, vertices, material);
    }
}
