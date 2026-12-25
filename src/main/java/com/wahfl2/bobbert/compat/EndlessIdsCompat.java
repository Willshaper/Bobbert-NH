package com.wahfl2.bobbert.compat;

import javax.annotation.Nullable;

import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.falsepattern.endlessids.mixin.helpers.SubChunkBlockHook;

/**
 * EndlessIDs stores block ids in four arrays, of which the upper ones are missing when they would be empty. The game's
 * own way to get them throws an exception.
 */
public class EndlessIdsCompat {

    public static byte[] getLowerBytes(ExtendedBlockStorage section) {
        return ((SubChunkBlockHook) section).eid$getB1();
    }

    public static @Nullable NibbleArray getSecondNibbles(ExtendedBlockStorage section) {
        return ((SubChunkBlockHook) section).eid$getB2Low();
    }

    public static @Nullable NibbleArray getThirdNibbles(ExtendedBlockStorage section) {
        return ((SubChunkBlockHook) section).eid$getB2High();
    }

    public static @Nullable byte[] getUpperBytes(ExtendedBlockStorage section) {
        return ((SubChunkBlockHook) section).eid$getB3();
    }
}
