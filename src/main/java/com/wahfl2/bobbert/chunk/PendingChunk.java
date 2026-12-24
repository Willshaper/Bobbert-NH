package com.wahfl2.bobbert.chunk;

import java.util.List;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.compat.LoadedMods;
import com.wahfl2.bobbert.compat.MultipartCompat;

/**
 * A chunk read from the cache whose tile entities are still missing. They are added on the client thread, one per
 * {@link #step()}, so that a chunk full of machines can be spread over several frames.
 * <p>
 * Many modded blocks crash the renderer when their tile entity is missing, so every block that wants one gets one. They
 * go straight into the chunk's map: the world never ticks them, and validate() has no chance to register them anywhere.
 */
class PendingChunk {

    final Chunk chunk;
    private final WorldClient world;
    private final NBTTagList tags;
    private final List<ChunkPosition> positions;
    private int nextTag, nextPosition;

    PendingChunk(WorldClient world, Chunk chunk, NBTTagList tags, List<ChunkPosition> positions) {
        this.world = world;
        this.chunk = chunk;
        this.tags = tags;
        this.positions = positions;
    }

    /** @return whether the chunk is complete */
    boolean step() {
        if (nextTag < tags.tagCount()) {
            readTile(tags.getCompoundTagAt(nextTag++));
            return false;
        }
        while (nextPosition < positions.size()) {
            ChunkPosition pos = positions.get(nextPosition++);
            if (!chunk.chunkTileEntityMap.containsKey(pos)) {
                createTile(pos);
                return false;
            }
        }
        return true;
    }

    private void readTile(NBTTagCompound tag) {
        try {
            TileEntity tile = LoadedMods.isMultipartLoaded() && "savedMultipart".equals(tag.getString("id"))
                ? MultipartCompat.createTile(world, tag)
                : TileEntity.createAndLoadEntity(tag);
            if (tile == null || tile.xCoord >> 4 != chunk.xPosition || tile.zCoord >> 4 != chunk.zPosition) return;
            put(new ChunkPosition(tile.xCoord & 15, tile.yCoord, tile.zCoord & 15), tile);
        } catch (Exception | LinkageError e) {
            Bobbert.LOG.debug("Could not read a cached tile entity", e);
        }
    }

    private void createTile(ChunkPosition pos) {
        int x = pos.chunkPosX, y = pos.chunkPosY, z = pos.chunkPosZ;
        try {
            TileEntity tile = chunk.getBlock(x, y, z)
                .createTileEntity(world, chunk.getBlockMetadata(x, y, z));
            if (tile == null) return;
            tile.xCoord = (chunk.xPosition << 4) + x;
            tile.yCoord = y;
            tile.zCoord = (chunk.zPosition << 4) + z;
            put(pos, tile);
        } catch (Exception | LinkageError e) {
            Bobbert.LOG.debug("Could not create a tile entity for a cached block", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void put(ChunkPosition pos, TileEntity tile) {
        tile.setWorldObj(world);
        chunk.chunkTileEntityMap.put(pos, tile);
    }
}
