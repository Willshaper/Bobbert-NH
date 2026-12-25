package com.wahfl2.bobbert.compat;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Postea replaces the old blocks in chunks from older versions. The server did that already in everything that it sends,
 * but only marks its own files.
 */
public class PosteaCompat {

    private static final String TAG = "POSTEA";
    private static final long CODE = findCode();

    private static long findCode() {
        try {
            return Class.forName("com.gtnewhorizons.postea.utility.ChunkFixerUtility")
                .getField("POSTEA_UPDATE_CODE")
                .getInt(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            return -1;
        }
    }

    public static void markUpToDate(NBTTagCompound level) {
        if (CODE != -1) level.setLong(TAG, CODE);
    }
}
