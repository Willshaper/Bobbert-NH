package com.wahfl2.bobbert.chunk;

import javax.annotation.Nullable;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * When a chunk of the server comes in, the game goes through all of its blocks to count them. After that, Angelica does
 * the same to find tile entities, and HydroEnergy to find its water, although most chunks have little or none of both.
 * This looks for all of it while counting. Only used on the client thread.
 */
public class ArrivingChunk {

    private static @Nullable Chunk chunk;
    private static @Nullable Thread thread;
    // Bit masks of sections
    private static int counted, withTiles, withDamWater;

    public static void start(Chunk arriving) {
        chunk = arriving;
        thread = Thread.currentThread();
        counted = withTiles = withDamWater = 0;
    }

    /** @return whether the section is done, so that the game does not have to count it */
    public static boolean count(ExtendedBlockStorage section) {
        if (thread != Thread.currentThread()) return false;
        int bit = 1 << (section.getYLocation() >> 4);
        BlockRuns.count(section, (index, block, traits) -> {
            if (traits.askForTile) withTiles |= bit;
            if (traits.damWater) withDamWater |= bit;
        });
        counted |= bit;
        return true;
    }

    /** All blocks are in. What other mods do with them comes after this. */
    public static int finish(int sections) {
        thread = null;
        return sections & (withTiles | ~counted);
    }

    /** Whether the chunk that came in last is this one, and has no water of HydroEnergy. */
    public static boolean hasNoDamWater(Chunk arrived) {
        if (chunk != arrived || withDamWater != 0) return false;
        ExtendedBlockStorage[] sections = arrived.getBlockStorageArray();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i] != null && (counted >> i & 1) == 0) return false;
        }
        return true;
    }

    static void forget() {
        chunk = null;
    }
}
