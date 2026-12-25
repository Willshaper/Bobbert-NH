package com.wahfl2.bobbert.chunk;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.chunk.storage.RegionFile;

import com.wahfl2.bobbert.Bobbert;

/**
 * The open files of the cache. They are not in the game's own {@link net.minecraft.world.chunk.storage.RegionFileCache}
 * because it closes everything when a world is left, which is just when the chunks around the player are written.
 */
class RegionFiles {

    private static final int MAX_OPEN = 256;

    private static final Map<File, RegionFile> OPEN = new ConcurrentHashMap<>();
    /** Reading and writing chunks takes the read lock, as a file can do both at once. Closing takes the write lock. */
    private static final ReadWriteLock LOCK = new ReentrantReadWriteLock();

    static @Nullable NBTTagCompound read(File directory, int x, int z) throws IOException {
        File path = getPath(directory, x, z);
        limitOpen();
        DataInputStream stream;
        LOCK.readLock()
            .lock();
        try {
            // Opening a file that does not exist would create it
            if (!OPEN.containsKey(path) && !path.exists()) return null;
            // This has everything in memory already
            stream = open(path).getChunkDataInputStream(x & 31, z & 31);
        } finally {
            LOCK.readLock()
                .unlock();
        }
        if (stream == null) return null;
        try {
            return CompressedStreamTools.read(stream);
        } finally {
            stream.close();
        }
    }

    static void write(File directory, int x, int z, NBTTagCompound tag) throws IOException {
        File path = getPath(directory, x, z);
        limitOpen();
        LOCK.readLock()
            .lock();
        try {
            path.getParentFile()
                .mkdirs();
            try (DataOutputStream stream = open(path).getChunkDataOutputStream(x & 31, z & 31)) {
                CompressedStreamTools.write(tag, stream);
            }
        } finally {
            LOCK.readLock()
                .unlock();
        }
    }

    /** Closes everything and runs the task before anything can be opened again. */
    static void closeAll(Runnable task) {
        LOCK.writeLock()
            .lock();
        try {
            for (RegionFile file : OPEN.values()) {
                try {
                    file.close();
                } catch (IOException e) {
                    Bobbert.LOG.warn("Could not close a file of the cache", e);
                }
            }
            OPEN.clear();
            task.run();
        } finally {
            LOCK.writeLock()
                .unlock();
        }
    }

    private static void limitOpen() {
        if (OPEN.size() >= MAX_OPEN) closeAll(() -> {});
    }

    private static RegionFile open(File path) {
        return OPEN.computeIfAbsent(path, RegionFile::new);
    }

    private static File getPath(File directory, int x, int z) {
        return new File(directory, "region/r." + (x >> 5) + "." + (z >> 5) + ".mca");
    }
}
