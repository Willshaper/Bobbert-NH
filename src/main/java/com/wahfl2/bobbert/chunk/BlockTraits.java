package com.wahfl2.bobbert.chunk;

import net.minecraft.block.Block;

import com.wahfl2.bobbert.ext.BlockExt;

/**
 * What a chunk needs to know about its blocks when it comes in. Asking each of the 4096 blocks of every section takes
 * longer than anything else, and nearly all blocks of a type give the same answer.
 */
public class BlockTraits {

    final boolean opaque;
    final boolean ticksRandomly;
    /** It can have a tile entity, depending on its metadata. */
    final boolean askForTile;
    /** The water of HydroEnergy's dams. */
    final boolean damWater;

    private BlockTraits(Block block) {
        opaque = block.isOpaqueCube();
        ticksRandomly = block.getTickRandomly();
        askForTile = canHaveTile(block);
        damWater = isDamWater(block.getClass());
    }

    static BlockTraits of(Block block) {
        BlockTraits traits = ((BlockExt) block).bobbert$getTraits();
        if (traits == null) {
            traits = new BlockTraits(block);
            ((BlockExt) block).bobbert$setTraits(traits);
        }
        return traits;
    }

    private static boolean canHaveTile(Block block) {
        try {
            // The original always answers the same
            return block.getClass()
                .getMethod("hasTileEntity", int.class)
                .getDeclaringClass() != Block.class || block.hasTileEntity(0);
        } catch (NoSuchMethodException | LinkageError e) {
            return true;
        }
    }

    private static boolean isDamWater(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if ("com.sinthoras.hydroenergy.blocks.HEWater".equals(c.getName())) return true;
        }
        return false;
    }
}
