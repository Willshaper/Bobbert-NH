package com.wahfl2.bobbert.mixin.late;

import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.wahfl2.bobbert.chunk.DistantFoliage;

/** Draws blocks as without Better Foliage when they are far away. */
@Pseudo
@Mixin(targets = "mods.betterfoliage.client.Hooks", remap = false)
public class BetterFoliageMixin {

    @WrapMethod(method = "getRenderTypeOverride")
    private static int bobbert$keepRenderType(IBlockAccess world, int x, int y, int z, int renderType,
        Operation<Integer> original) {
        if (DistantFoliage.isWithoutBetterFoliage(x, z)) return renderType;
        int changed = original.call(world, x, y, z, renderType);
        return changed != renderType && DistantFoliage.leaveOutBetterFoliage(x, z) ? renderType : changed;
    }

    @WrapMethod(method = "overrideIsOpaqueCube")
    private static boolean bobbert$keepOpaque(IBlockAccess world, int x, int y, int z, boolean opaque,
        Operation<Boolean> original) {
        if (!opaque || DistantFoliage.isWithoutBetterFoliage(x, z)) return opaque;
        return original.call(world, x, y, z, true) || DistantFoliage.leaveOutBetterFoliage(x, z);
    }
}
