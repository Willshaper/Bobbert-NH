package com.wahfl2.bobbert.mixin.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wahfl2.bobbert.chunk.ParticleGenerators;
import com.wahfl2.bobbert.ext.ParticleGeneratorExt;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.common.tileentities.TileParticleGenerator", remap = false)
public class ParticleGeneratorMixin implements ParticleGeneratorExt {

    @Shadow
    public boolean isInStabilizerMode;

    @Override
    public boolean bobbert$isDecoration() {
        return !isInStabilizerMode;
    }

    /** It makes no particles that are farther away from the player than this. */
    @ModifyExpressionValue(
        method = { "updateEntity", "func_145845_h" },
        at = @At(value = "CONSTANT", args = "doubleValue=256.0"))
    private double bobbert$raiseRange(double range) {
        return Math.max(range, ParticleGenerators.getRange());
    }
}
