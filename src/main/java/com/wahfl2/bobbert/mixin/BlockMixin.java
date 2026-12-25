package com.wahfl2.bobbert.mixin;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.wahfl2.bobbert.chunk.BlockTraits;
import com.wahfl2.bobbert.ext.BlockExt;

@Mixin(Block.class)
public class BlockMixin implements BlockExt {

    /** Looking them up in a map took longer than everything that is done with them. */
    @Unique
    private BlockTraits bobbert$traits;

    @Override
    public BlockTraits bobbert$getTraits() {
        return bobbert$traits;
    }

    @Override
    public void bobbert$setTraits(BlockTraits traits) {
        bobbert$traits = traits;
    }
}
