package com.wahfl2.bobbert.chunk;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.wahfl2.bobbert.Bobbert;

public class FakeChunkStorage extends AnvilChunkLoader {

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
    public PendingChunk deserialize(int x, int z, NBTTagCompound tag, WorldClient world) {
        EmptyArrays.dropUnusedBits(tag.getCompoundTag("Level"));
        Object[] data = this.checkedReadChunkFromNBT__Async(world, x, z, tag);
        if (data == null) {
            return null;
        }
        Chunk chunk = (Chunk) data[0];
        EmptyArrays.shareEmptyLight(chunk);
        NBTTagCompound level = ((NBTTagCompound) data[1]).getCompoundTag("Level");
        return new PendingChunk(world, chunk, level.getTagList("TileEntities", 10), findTilePositions(chunk));
    }

    private static List<ChunkPosition> findTilePositions(Chunk chunk) {
        List<ChunkPosition> positions = new ArrayList<>();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null || section.isEmpty()) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        Block block = section.getBlockByExtId(x, y, z);
                        if (block.hasTileEntity(section.getExtBlockMetadata(x, y, z))) {
                            positions.add(new ChunkPosition(x, section.getYLocation() + y, z));
                        }
                    }
                }
            }
        }
        return positions;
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

        RegionFiles.write(this.chunkSaveLocation, chunk.xPosition, chunk.zPosition, root);
    }

    /**
     * Deletes the parts of the cache (32x32 chunks each) that were not written to for this many days, and then the
     * oldest ones until the rest fits. 0 is no limit.
     */
    public void deleteOld(int days, int maxMegabytes) {
        File[] files = new File(this.chunkSaveLocation, "region").listFiles((dir, name) -> name.endsWith(".mca"));
        if (files == null) return;
        Map<File, Long> written = new HashMap<>();
        long size = 0;
        for (File file : files) {
            written.put(file, file.lastModified());
            size += file.length();
        }
        Arrays.sort(files, Comparator.comparing(written::get));

        long limit = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        int deleted = 0;
        for (File file : files) {
            boolean tooOld = days > 0 && written.get(file) < limit;
            boolean tooMuch = maxMegabytes > 0 && size >> 20 >= maxMegabytes;
            if (!tooOld && !tooMuch) break;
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
