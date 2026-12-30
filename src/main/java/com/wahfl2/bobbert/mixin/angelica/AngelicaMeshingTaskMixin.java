package com.wahfl2.bobbert.mixin.angelica;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizons.angelica.rendering.celeritas.AngelicaChunkBuilderMeshingTask;
import com.gtnewhorizons.angelica.rendering.celeritas.AngelicaChunkBuildContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.chunk.DistantFoliage;
import com.wahfl2.bobbert.chunk.FakeChunkManager;
import com.wahfl2.bobbert.chunk.ParticleGenerators;
import com.wahfl2.bobbert.ext.BuildContextExt;

@Mixin(value = AngelicaChunkBuilderMeshingTask.class, remap = false)
public class AngelicaMeshingTaskMixin {

    /** A tile entity read from the cache can lack data its block needs. Skip that block instead of crashing. */
    @WrapOperation(
        method = "drawBlock",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderBlocks;renderBlockByRenderType(Lnet/minecraft/block/Block;III)Z",
            remap = true))
    private boolean bobbert$drawSafely(RenderBlocks renderer, Block block, int x, int y, int z,
        Operation<Boolean> original, @Local(argsOnly = true) Tessellator tessellator) {
        if (DistantFoliage.skipsPlant(renderer.blockAccess, block, x, y, z)) return false;
        try {
            return original.call(renderer, block, x, y, z);
        } catch (Exception | LinkageError e) {
            if (!FakeChunkManager.wasFakeNear(x, z)) {
                throw e;
            }
            FakeChunkManager.logSkippedBlock(block, x, y, z, e);
            tessellator.reset();
            return false;
        }
    }

    @WrapOperation(
        method = "execute(Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildContext;Lorg/embeddedt/embeddium/impl/util/task/CancellationToken;)Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildOutput;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/tileentity/TileEntityRendererDispatcher;hasSpecialRenderer(Lnet/minecraft/tileentity/TileEntity;)Z",
            remap = true))
    private boolean bobbert$hideCachedBlockEntities(TileEntityRendererDispatcher dispatcher, TileEntity tile,
        Operation<Boolean> original) {
        if (BobbertConfig.noBlockEntities && !ParticleGenerators.isGenerator(tile)
            && FakeChunkManager.isFromDisk(tile.xCoord >> 4, tile.zCoord >> 4)) {
            return false;
        }
        return original.call(dispatcher, tile);
    }

    @Inject(method = "encodeTessellated", at = @At("HEAD"))
    private static void bobbert$setBlock(CallbackInfo ci, @Local(argsOnly = true) Block block,
        @Local(argsOnly = true) AngelicaChunkBuildContext context) {
        ((BuildContextExt) context).bobbert$setBlock(block);
    }
}
