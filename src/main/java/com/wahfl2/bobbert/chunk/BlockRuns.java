package com.wahfl2.bobbert.chunk;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.wahfl2.bobbert.compat.EndlessIdsCompat;
import com.wahfl2.bobbert.ext.SectionExt;

import cpw.mods.fml.common.Loader;

/**
 * Tells whether a block of a section is the same as the one before it, which most are. Comparing their ids is much
 * faster than looking up both blocks. The index goes through x first, then z, then y.
 */
class BlockRuns {

    private static final boolean ENDLESS_IDS = Loader.isModLoaded("endlessids");

    private final byte[] lower;
    private final @Nullable byte[] second, third, upper;

    BlockRuns(ExtendedBlockStorage section) {
        lower = ENDLESS_IDS ? EndlessIdsCompat.getLowerBytes(section) : section.getBlockLSBArray();
        second = getData(ENDLESS_IDS ? EndlessIdsCompat.getSecondNibbles(section) : section.getBlockMSBArray());
        third = ENDLESS_IDS ? getData(EndlessIdsCompat.getThirdNibbles(section)) : null;
        upper = ENDLESS_IDS ? EndlessIdsCompat.getUpperBytes(section) : null;
    }

    private static @Nullable byte[] getData(@Nullable NibbleArray nibbles) {
        return nibbles == null ? null : nibbles.data;
    }

    boolean isSameAsBefore(int index) {
        return index > 0 && lower[index] == lower[index - 1]
            && (second == null || getNibble(second, index) == getNibble(second, index - 1))
            && (third == null || getNibble(third, index) == getNibble(third, index - 1))
            && (upper == null || upper[index] == upper[index - 1]);
    }

    private static int getNibble(byte[] nibbles, int index) {
        return nibbles[index >> 1] >> ((index & 1) << 2) & 15;
    }

    interface Visitor {

        /** For each block that can have a tile entity, or is dam water. */
        void visit(int index, Block block, BlockTraits traits);
    }

    /** Counts the blocks as the game does, which includes removing those that don't exist any more. */
    static void count(ExtendedBlockStorage section, Visitor visitor) {
        int count = 0, ticking = 0;
        BlockRuns runs = new BlockRuns(section);
        Block block = Blocks.air;
        BlockTraits traits = null;
        for (int i = 0; i < 4096; i++) {
            if (!runs.isSameAsBefore(i)) {
                int x = i & 15, y = i >> 8, z = i >> 4 & 15;
                block = section.getBlockByExtId(x, y, z);
                if (block == null) {
                    block = Blocks.air;
                    section.func_150818_a(x, y, z, block);
                }
                if (block != Blocks.air) traits = BlockTraits.of(block);
            }
            if (block == Blocks.air) continue;
            count++;
            if (traits.ticksRandomly) ticking++;
            if (traits.askForTile || traits.damWater) visitor.visit(i, block, traits);
        }
        ((SectionExt) section).bobbert$setBlockCount(count, ticking);
    }
}
