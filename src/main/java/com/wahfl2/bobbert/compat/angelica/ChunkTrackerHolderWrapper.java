package com.wahfl2.bobbert.compat.angelica;

import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTracker;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTrackerHolder;
import net.minecraft.client.multiplayer.WorldClient;

public class ChunkTrackerHolderWrapper {
    /** Whether the server has yet to send the data of this tile entity. */
    public static boolean isWaitingForData(net.minecraft.tileentity.TileEntity tile) {
        return ((com.gtnewhorizons.angelica.mixins.interfaces.AwaitingDescriptorTE) tile).angelica$isAwaitingDescriptor();
    }

    /** Whether chunks are drawn before all their neighbours are there. */
    public static boolean drawsWithoutNeighbours() {
        return com.gtnewhorizons.angelica.config.AngelicaConfig.useVanillaChunkTracking;
    }

    public static ChunkTracker get(WorldClient world) {
        return ChunkTrackerHolder.get(world);
    }
}
