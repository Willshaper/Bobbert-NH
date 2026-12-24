package com.wahfl2.bobbert.chunk;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.wahfl2.bobbert.compat.angelica.ChunkTrackerHolderWrapper;

/**
 * A real chunk that has just replaced a fake one. The server sends its tile entities a moment after its blocks, so the
 * mesh of the fake chunk stays until they are in: many blocks would flash their default look otherwise. Then only the
 * sections that look different are drawn again, which usually is none of them.
 */
class Arrival {

    private static final long QUIET_NANOS = 250_000_000L;
    private static final long MAX_NANOS = 6_000_000_000L;

    final Chunk fake;
    private final long start = System.nanoTime();
    private volatile long lastChange = start;
    // Bit masks of sections: those that something wanted to redraw, and those with other blocks or light
    private final AtomicInteger dirty = new AtomicInteger();
    private volatile int different;
    private volatile boolean compared;
    private boolean started;
    // The tile entities not yet seen complete in the real chunk
    private final Iterator<Map.Entry<ChunkPosition, TileEntity>> tiles;
    private Map.Entry<ChunkPosition, TileEntity> next;

    Arrival(Chunk fake) {
        this.fake = fake;
        List<Map.Entry<ChunkPosition, TileEntity>> list = new ArrayList<>();
        for (Object o : fake.chunkTileEntityMap.entrySet()) {
            @SuppressWarnings("unchecked")
            Map.Entry<ChunkPosition, TileEntity> entry = (Map.Entry<ChunkPosition, TileEntity>) o;
            list.add(entry);
            // Their special models belong to the tile entity itself, so these have to be drawn again
            markDirty(entry.getKey().chunkPosY >> 4);
        }
        this.tiles = list.iterator();
    }

    void hold(int sectionY) {
        markDirty(sectionY);
        lastChange = System.nanoTime();
    }

    private void markDirty(int sectionY) {
        dirty.accumulateAndGet(1 << sectionY, (a, b) -> a | b);
    }

    /** Whether the real chunk has its blocks. Until then, the redraw that comes with them is not needed. */
    boolean hasBlocks() {
        return started;
    }

    /** @return whether the chunk can be drawn now */
    boolean update(Chunk real) {
        if (!started) {
            started = true;
            FakeChunkManager.runInBackground(() -> compare(real));
        }
        long now = System.nanoTime();
        return now - start > MAX_NANOS || compared && now - lastChange > QUIET_NANOS && hasAllTileEntities(real);
    }

    void redraw(WorldClient world) {
        int x = fake.xPosition << 4, z = fake.zPosition << 4, inside = dirty.get();
        // Without the comparison nothing is known
        int around = compared ? different : 0xFFFF;
        for (int section = 0; section < 16; section++) {
            int y = section << 4;
            if ((around >> section & 1) != 0) {
                world.markBlockRangeForRenderUpdate(x, y, z, x + 15, y + 15, z + 15);
            } else if ((inside >> section & 1) != 0) {
                // One block less on each side, as this also redraws the sections next to the range
                world.markBlockRangeForRenderUpdate(x + 1, y + 1, z + 1, x + 14, y + 14, z + 14);
            }
        }
    }

    boolean hasAllTileEntities(Chunk real) {
        while (true) {
            if (next == null) {
                if (!tiles.hasNext()) return true;
                next = tiles.next();
            }
            ChunkPosition pos = next.getKey();
            int x = pos.chunkPosX, y = pos.chunkPosY, z = pos.chunkPosZ;
            // Otherwise the block changed in the meantime
            if (real.getBlock(x, y, z) == fake.getBlock(x, y, z)) {
                TileEntity tile = (TileEntity) real.chunkTileEntityMap.get(pos);
                if (tile == null || tile.getClass() != next.getValue()
                    .getClass() || ChunkTrackerHolderWrapper.isWaitingForData(tile)) {
                    return false;
                }
            }
            next = null;
        }
    }

    private void compare(Chunk real) {
        int mask = 0xFFFF;
        try {
            ExtendedBlockStorage[] a = real.getBlockStorageArray(), b = fake.getBlockStorageArray();
            mask = 0;
            for (int i = 0; i < a.length; i++) {
                if (!looksEqual(a[i], b[i])) mask |= 1 << i;
            }
        } finally {
            different = mask;
            compared = true;
        }
    }

    private static boolean looksEqual(ExtendedBlockStorage a, ExtendedBlockStorage b) {
        if (a == b) return true;
        boolean sky = a != null && b != null && a.getSkylightArray() != null && b.getSkylightArray() != null;
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    Block block = a == null ? Blocks.air : a.getBlockByExtId(x, y, z);
                    if (block != (b == null ? Blocks.air : b.getBlockByExtId(x, y, z))) return false;
                    if (a == null || b == null) continue;
                    if (a.getExtBlockMetadata(x, y, z) != b.getExtBlockMetadata(x, y, z)
                        || a.getExtBlocklightValue(x, y, z) != b.getExtBlocklightValue(x, y, z)
                        || sky && a.getExtSkylightValue(x, y, z) != b.getExtSkylightValue(x, y, z)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
