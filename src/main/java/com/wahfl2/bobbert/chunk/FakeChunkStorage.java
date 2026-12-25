package com.wahfl2.bobbert.chunk;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.commons.io.FileUtils;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.compat.PosteaCompat;

public class FakeChunkStorage extends AnvilChunkLoader {

    private static final ThreadLocal<Boolean> READING = ThreadLocal.withInitial(() -> false);

    public FakeChunkStorage(File file) {
        super(file);
    }

    public static FakeChunkStorage getFor(File file) {
        return new FakeChunkStorage(file);
    }

    public NBTTagCompound loadTag(int x, int z) throws IOException {
        return RegionFiles.read(this.chunkSaveLocation, x, z);
    }

    /** Reads everything but the tile entities. Can be called on any thread. */
    public PendingChunk deserialize(int x, int z, NBTTagCompound tag, WorldClient world,
        boolean simpleUnderground) {
        EmptyArrays.dropUnusedBits(tag.getCompoundTag("Level"));
        Object[] data;
        READING.set(true);
        try {
            data = this.checkedReadChunkFromNBT__Async(world, x, z, tag);
        } finally {
            READING.set(false);
        }
        if (data == null) {
            return null;
        }
        Chunk chunk = (Chunk) data[0];
        EmptyArrays.shareEmptyLight(chunk);
        NBTTagCompound level = ((NBTTagCompound) data[1]).getCompoundTag("Level");
        int hidden = simpleUnderground ? Underground.findHidden(chunk) : 0;
        Underground.hide(chunk, hidden);
        NBTTagList tileEntities = Underground.withoutHidden(level.getTagList("TileEntities", 10), hidden);
        return new PendingChunk(world, chunk, tileEntities, scan(chunk));
    }

    /** Counts the blocks, removes those that don't exist any more and finds the ones with a tile entity. */
    private static List<ChunkPosition> scan(Chunk chunk) {
        List<ChunkPosition> positions = new ArrayList<>();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null || section instanceof Underground.SolidSection) continue;
            BlockRuns.count(section, (index, block, traits) -> {
                int x = index & 15, y = index >> 8, z = index >> 4 & 15;
                if (traits.askForTile && block.hasTileEntity(section.getExtBlockMetadata(x, y, z))) {
                    positions.add(new ChunkPosition(x, section.getYLocation() + y, z));
                }
            });
        }
        return positions;
    }

    /** Whether this thread reads a cached chunk, whose blocks are counted by {@link #scan} together with the rest. */
    public static boolean isReading() {
        return READING.get();
    }

    /** Writes the chunk to the disk. Can be called on any thread, as the tile entities are already written. */
    public void save(Chunk chunk, NBTTagList tileEntities) throws IOException {
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound level = new NBTTagCompound();
        root.setTag("Level", level);
        root.setInteger("DataVersion", 1343);

        this.writeChunkToNBT(chunk, chunk.worldObj, level);
        level.setTag("TileEntities", tileEntities);
        level.removeTag("TileTicks");
        PosteaCompat.markUpToDate(level);

        RegionFiles.write(this.chunkSaveLocation, chunk.xPosition, chunk.zPosition, root);
    }

    /**
     * Deletes the parts of this dimension (32x32 chunks each) that were not written to for this many days, and then the
     * oldest ones of all dimensions until the rest fits. 0 is no limit.
     */
    public void deleteOld(File cacheFolder, int days, int maxMegabytes) {
        if (!cacheFolder.exists()) return;
        Collection<File> files = FileUtils.listFiles(cacheFolder, new String[] { "mca" }, true);
        File thisDimension = new File(this.chunkSaveLocation, "region");
        Map<File, Long> written = new HashMap<>();
        long size = 0;
        for (File file : files) {
            written.put(file, file.lastModified());
            size += file.length();
        }
        List<File> oldestFirst = new ArrayList<>(files);
        oldestFirst.sort(Comparator.comparing(written::get));

        long limit = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        int deleted = 0;
        for (File file : oldestFirst) {
            boolean tooOld = days > 0 && written.get(file) < limit
                && file.getParentFile()
                    .equals(thisDimension);
            boolean tooMuch = maxMegabytes > 0 && size >> 20 >= maxMegabytes;
            if (!tooOld && !tooMuch) continue;
            long length = file.length();
            if (file.delete()) {
                size -= length;
                deleted++;
            }
        }
        if (deleted > 0) {
            Bobbert.LOG.info("Deleted {} old files from the cache, {} MB are left", deleted, size >> 20);
        }
    }
}
