package com.wahfl2.bobbert.chunk;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.chunk.storage.RegionFileCache;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.util.ChunkPos;

public class FakeChunkStorage extends AnvilChunkLoader {

    public FakeChunkStorage(File file) {
        super(file);
    }

    public static FakeChunkStorage getFor(File file) {
        return new FakeChunkStorage(file);
    }

    public NBTTagCompound loadTag(ChunkPos pos) throws IOException {
        // Reading from a region that does not exist would create an empty file for it
        if (!new File(this.chunkSaveLocation, "region/r." + (pos.x >> 5) + "." + (pos.z >> 5) + ".mca").exists()) {
            return null;
        }
        try (DataInputStream stream = RegionFileCache.getChunkInputStream(this.chunkSaveLocation, pos.x, pos.z)) {
            return stream == null ? null : CompressedStreamTools.read(stream);
        }
    }

    /** Reads everything but the tile entities. Can be called on any thread. */
    public PendingChunk deserialize(ChunkPos pos, NBTTagCompound tag, WorldClient world) {
        Object[] data = this.checkedReadChunkFromNBT__Async(world, pos.x, pos.z, tag);
        if (data == null) {
            return null;
        }
        Chunk chunk = (Chunk) data[0];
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

        try (DataOutputStream stream = RegionFileCache
            .getChunkOutputStream(this.chunkSaveLocation, chunk.xPosition, chunk.zPosition)) {
            CompressedStreamTools.write(root, stream);
        }
    }

    /** Deletes the parts of the cache (32x32 chunks each) that were not written to for this many days. */
    public void deleteOld(int days) {
        File[] files = new File(this.chunkSaveLocation, "region").listFiles((dir, name) -> name.endsWith(".mca"));
        if (files == null) return;
        long limit = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        for (File file : files) {
            if (file.lastModified() < limit && file.delete()) {
                Bobbert.LOG.info("Deleted {} from the cache, it was older than {} days", file.getName(), days);
            }
        }
    }
}
