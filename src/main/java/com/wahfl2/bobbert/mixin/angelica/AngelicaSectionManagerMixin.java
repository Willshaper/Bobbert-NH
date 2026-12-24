package com.wahfl2.bobbert.mixin.angelica;

import org.embeddedt.embeddium.impl.render.chunk.RenderSection;
import org.embeddedt.embeddium.impl.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.wahfl2.bobbert.chunk.FakeChunkManager;

@Mixin(value = RenderSectionManager.class, remap = false)
public class AngelicaSectionManagerMixin {

    @Inject(method = "scheduleRebuild(IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void bobbert$waitForTileEntities(int x, int y, int z, boolean important, CallbackInfo ci) {
        if (FakeChunkManager.holdRebuild(x, y, z)) {
            ci.cancel();
        }
    }

    /** For the rebuilds that were scheduled just before the real chunk came in. */
    @ModifyExpressionValue(
        method = "submitRebuildTasks",
        at = @At(
            value = "INVOKE",
            target = "Lorg/embeddedt/embeddium/impl/render/chunk/RenderSection;isDisposed()Z"))
    private boolean bobbert$dropScheduled(boolean disposed, @Local RenderSection section) {
        if (disposed) return true;
        if (section.isBuilt() && FakeChunkManager
            .holdRebuild(section.getChunkX(), section.getChunkY(), section.getChunkZ())) {
            section.setPendingUpdate(null);
            return true;
        }
        return false;
    }
}
