package com.wahfl2.bobbert.mixin.angelica;

import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.parameters.AlphaCutoffParameter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wahfl2.bobbert.ext.MaterialExt;

/** Four bits of the material end up in the shader. Angelica uses the lowest for mipmaps, two more, and not the last. */
@Mixin(value = Material.class, remap = false)
public class AngelicaMaterialMixin implements MaterialExt {

    @Unique
    private static final int FADES = 8, MIPPED = 1;

    @Shadow
    @Final
    public AlphaCutoffParameter alphaCutoff;
    @Shadow
    @Final
    public boolean mipped;

    @Unique
    private int bobbert$fades;
    @Unique
    private volatile Material bobbert$fadingPlant, bobbert$fadingFoliage;

    @ModifyReturnValue(method = "bits", at = @At("RETURN"))
    private int bobbert$addMark(int bits) {
        return bobbert$fades == 0 ? bits : bits & ~MIPPED | bobbert$fades;
    }

    @Override
    public void bobbert$setMark(int mark) {
        bobbert$fades = mark;
    }

    /** Only what has mipmaps and see-through pixels can fade, as the shader needs both. That is all plants. */
    @Override
    public Material bobbert$getFading(boolean plant) {
        Material self = (Material) (Object) this;
        if (!mipped || !self.pass.supportsFragmentDiscard()) return self;
        Material fading = plant ? bobbert$fadingPlant : bobbert$fadingFoliage;
        if (fading == null) {
            fading = new Material(self.pass, alphaCutoff, true);
            // They always have mipmaps, so that bit can tell which distance counts
            ((MaterialExt) (Object) fading).bobbert$setMark(plant ? FADES | MIPPED : FADES);
            if (plant) bobbert$fadingPlant = fading;
            else bobbert$fadingFoliage = fading;
        }
        return fading;
    }
}
