package com.wahfl2.bobbert.ext;

import net.minecraft.network.play.server.S26PacketMapChunkBulk;

public interface ChunkBulkPacketExt {

    /** A packet with only one of the chunks in this one. */
    S26PacketMapChunkBulk bobbert$single(int index);
}
