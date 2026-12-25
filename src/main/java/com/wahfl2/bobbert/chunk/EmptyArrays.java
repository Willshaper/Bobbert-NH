package com.wahfl2.bobbert.chunk;

import java.util.Arrays;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Most of the memory of a cached chunk goes to arrays with one value per block, and about half of those hold nothing
 * but zeros. Leaving them out makes a large render distance affordable.
 */
public class EmptyArrays {

    private static final byte[] ZEROS = new byte[4096];
    // The upper bits of block ids and metadata, by EndlessIDs. It takes a missing array as zeros, but only when the
    // ones before it in the same row are missing too.
    private static final String[][] OPTIONAL = { { "BlocksB3", "BlocksB2Hi", "Add" }, { "Data2", "Data1High" } };

    /** The light of every section that has none. */
    private static final NibbleArray NO_LIGHT = new SharedNibbleArray();

    /** Before the chunk is read. */
    static void dropUnusedBits(NBTTagCompound level) {
        NBTTagList sections = level.getTagList("Sections", 10);
        for (int i = 0; i < sections.tagCount(); i++) {
            NBTTagCompound section = sections.getCompoundTagAt(i);
            for (String[] names : OPTIONAL) {
                for (String name : names) {
                    if (!section.hasKey(name)) continue;
                    if (!isEmpty(section.getByteArray(name))) break;
                    section.removeTag(name);
                }
            }
        }
    }

    /** After the chunk is read. */
    static void shareEmptyLight(Chunk chunk) {
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null) continue;
            if (isEmpty(section.getBlocklightArray())) section.setBlocklightArray(NO_LIGHT);
            if (isEmpty(section.getSkylightArray())) section.setSkylightArray(NO_LIGHT);
        }
    }

    /** Has to be asked before a value is written: a shared array needs to be replaced first. */
    public static boolean isShared(NibbleArray array) {
        return array == NO_LIGHT;
    }

    private static boolean isEmpty(NibbleArray array) {
        return array != null && isEmpty(array.data);
    }

    private static boolean isEmpty(byte[] data) {
        return data.length == ZEROS.length ? Arrays.equals(data, ZEROS)
            : data.length == NO_LIGHT.data.length && Arrays.equals(data, NO_LIGHT.data);
    }

    private static class SharedNibbleArray extends NibbleArray {

        private SharedNibbleArray() {
            super(4096, 4);
        }

        /** Would change the light of all chunks. */
        @Override
        public void set(int x, int y, int z, int value) {}
    }
}
