package com.wahfl2.bobbert.chunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.chunk.Chunk;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.util.ChunkPos;

/**
 * Writes unloaded chunks to the cache. The client thread only writes the tile entities, a few per frame, and a
 * background thread does the rest: nothing changes the blocks of an unloaded chunk any more.
 */
class ChunkSaver {

    // A single thread, so that a newer version of a chunk is always written after an older one
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(backgroundThreads("saving"));

    static {
        // The game does not wait for background threads when it closes
        Runtime.getRuntime()
            .addShutdownHook(new Thread(() -> {
                EXECUTOR.shutdown();
                try {
                    EXECUTOR.awaitTermination(15, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {}
            }, "bobbert-shutdown"));
    }

    private static final int MAX_WAITING = 100;

    private final FakeChunkStorage storage;
    private final Deque<Job> queue = new ArrayDeque<>();
    // Everything that is not on the disk yet
    private final Map<Long, Chunk> unsaved = new ConcurrentHashMap<>();

    ChunkSaver(FakeChunkStorage storage) {
        this.storage = storage;
    }

    static ThreadFactory backgroundThreads(String name) {
        return task -> {
            Thread thread = new Thread(task, "bobbert-" + name);
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY + 1);
            return thread;
        };
    }

    void add(Chunk chunk) {
        unsaved.put(ChunkPos.toLong(chunk.xPosition, chunk.zPosition), chunk);
        queue.add(new Job(chunk));
    }

    Chunk getUnsaved(long pos) {
        return unsaved.get(pos);
    }

    int countUnsaved() {
        return unsaved.size();
    }

    /** Whether saving needs the next free time more than loading does. */
    boolean isBehind() {
        return queue.size() > MAX_WAITING;
    }

    void work(BooleanSupplier shouldKeepTicking) {
        while (!queue.isEmpty() && shouldKeepTicking.getAsBoolean()) {
            Job job = queue.peekFirst();
            if (!job.writeNextTile()) {
                queue.removeFirst();
                EXECUTOR.execute(job);
            }
        }
    }

    /** For when the world is gone: nothing uses the tile entities any more, so they can be written in the background. */
    void finish() {
        for (Job job : queue) {
            EXECUTOR.execute(job);
        }
        queue.clear();
        EXECUTOR.execute(() -> RegionFiles.closeAll(() -> {}));
    }

    static void runInBackground(Runnable task) {
        EXECUTOR.execute(task);
    }

    private class Job implements Runnable {

        private final Chunk chunk;
        private final Iterator<TileEntity> tiles;
        private final NBTTagList tags = new NBTTagList();

        private Job(Chunk chunk) {
            this.chunk = chunk;
            List<TileEntity> list = new ArrayList<>();
            for (Object tile : chunk.chunkTileEntityMap.values()) {
                list.add((TileEntity) tile);
            }
            this.tiles = list.iterator();
        }

        private boolean writeNextTile() {
            if (!tiles.hasNext()) return false;
            TileEntity tile = tiles.next();
            try {
                NBTTagCompound tag = new NBTTagCompound();
                tile.writeToNBT(tag);
                tags.appendTag(tag);
            } catch (Exception | LinkageError e) {
                Bobbert.LOG.debug("Could not cache a tile entity", e);
            }
            return true;
        }

        @Override
        public void run() {
            try {
                while (writeNextTile());
                storage.save(chunk, tags);
            } catch (Exception | LinkageError e) {
                Bobbert.LOG.warn("Could not cache chunk {}, {}", chunk.xPosition, chunk.zPosition, e);
            } finally {
                unsaved.remove(ChunkPos.toLong(chunk.xPosition, chunk.zPosition), chunk);
            }
        }
    }
}
