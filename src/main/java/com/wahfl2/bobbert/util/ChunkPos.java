package com.wahfl2.bobbert.util;

/** Chunk coordinates packed into a long, the same way as the game's own chunk maps do it. */
public class ChunkPos {

    private static final long INT_MASK = 0xFFFFFFFFL;

    public static long toLong(int x, int z) {
        return (x & INT_MASK) | ((z & INT_MASK) << 32);
    }

    public static int getPackedX(long pos) {
        return (int) pos;
    }

    public static int getPackedZ(long pos) {
        return (int) (pos >>> 32);
    }
}
