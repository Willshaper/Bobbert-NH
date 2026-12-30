package com.wahfl2.bobbert.mixin.angelica;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.chunk.FakeChunkManager;
import com.wahfl2.bobbert.chunk.ParticleGenerators;

@Mixin(value = CeleritasWorldRenderer.class, remap = false)
public class AngelicaWorldRendererMixin {

    @Unique
    private static final Set<Class<?>> bobbert$broken = ConcurrentHashMap.newKeySet();

    /** Some models need what their tile entity sets up when it joins the world, which cached ones never do. */
    @WrapOperation(
        method = "dispatchTE",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/tileentity/TileEntityRendererDispatcher;renderTileEntity(Lnet/minecraft/tileentity/TileEntity;F)V",
            remap = true))
    private void bobbert$drawModelSafely(TileEntityRendererDispatcher dispatcher, TileEntity tile, float partialTicks,
        Operation<Void> original) {
        if (!FakeChunkManager.isShown(tile.xCoord >> 4, tile.zCoord >> 4)) {
            original.call(dispatcher, tile, partialTicks);
            return;
        }
        // The mesh of a chunk that was real until now still lists its models
        if (BobbertConfig.noBlockEntities && !ParticleGenerators.isRunning(tile)
            || bobbert$broken.contains(tile.getClass())) return;
        int depth = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);
        try {
            original.call(dispatcher, tile, partialTicks);
        } catch (Exception | LinkageError e) {
            bobbert$broken.add(tile.getClass());
            Bobbert.LOG.warn("Not drawing the model of cached {}", tile.getClass().getName(), e);
            while (GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH) > depth) {
                GL11.glPopMatrix();
            }
            Tessellator.instance.reset();
        }
    }
}
