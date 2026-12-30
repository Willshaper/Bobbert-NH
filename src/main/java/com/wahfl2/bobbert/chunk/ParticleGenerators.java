package com.wahfl2.bobbert.chunk;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;

import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.ext.ParticleGeneratorExt;

/** Keeps the Particle Generators of Draconic Evolution running in cached chunks, the only blocks that do anything there. */
public class ParticleGenerators {

    private static final Set<TileEntity> SHOWN = new LinkedHashSet<>();

    /** @return how far away they still run, in blocks */
    public static double getRange() {
        return BobbertConfig.particleGeneratorDistance * 16.0;
    }

    /** Whether this is one that runs although it is in a cached chunk. */
    public static boolean isRunning(TileEntity tile) {
        if (!isGenerator(tile)) return false;
        EntityLivingBase viewer = Minecraft.getMinecraft().renderViewEntity;
        double range = getRange();
        return viewer != null && tile.getDistanceFrom(viewer.posX, viewer.posY, viewer.posZ) < range * range;
    }

    public static boolean isGenerator(TileEntity tile) {
        return tile instanceof ParticleGeneratorExt && ((ParticleGeneratorExt) tile).bobbert$isDecoration();
    }

    static void add(Chunk chunk) {
        for (Object tile : chunk.chunkTileEntityMap.values()) {
            if (isGenerator((TileEntity) tile)) SHOWN.add((TileEntity) tile);
        }
    }

    static void clear() {
        SHOWN.clear();
    }

    /** They only make particles in here, which the world does for the real ones. */
    static void tick(FakeChunkManager manager) {
        Iterator<TileEntity> iterator = SHOWN.iterator();
        while (iterator.hasNext()) {
            TileEntity tile = iterator.next();
            Chunk chunk = manager.getChunk(tile.xCoord >> 4, tile.zCoord >> 4);
            if (chunk == null || chunk.chunkTileEntityMap
                .get(new ChunkPosition(tile.xCoord & 15, tile.yCoord, tile.zCoord & 15)) != tile) {
                iterator.remove();
            } else if (isRunning(tile)) {
                tile.updateEntity();
            }
        }
    }
}
