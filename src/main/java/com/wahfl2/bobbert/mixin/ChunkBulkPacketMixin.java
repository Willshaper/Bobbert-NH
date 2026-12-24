package com.wahfl2.bobbert.mixin;

import net.minecraft.network.play.server.S26PacketMapChunkBulk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.wahfl2.bobbert.ext.ChunkBulkPacketExt;

@Mixin(S26PacketMapChunkBulk.class)
public class ChunkBulkPacketMixin implements ChunkBulkPacketExt {

    @Shadow(remap = false)
    private int[] field_149266_a;
    @Shadow(remap = false)
    private int[] field_149264_b;
    @Shadow(remap = false)
    private int[] field_149265_c;
    @Shadow(remap = false)
    private int[] field_149262_d;
    @Shadow(remap = false)
    private byte[][] field_149260_f;
    @Shadow(remap = false)
    private boolean field_149267_h;

    @Override
    public S26PacketMapChunkBulk bobbert$single(int index) {
        S26PacketMapChunkBulk packet = new S26PacketMapChunkBulk();
        ChunkBulkPacketMixin single = (ChunkBulkPacketMixin) (Object) packet;
        single.field_149266_a = new int[] { field_149266_a[index] };
        single.field_149264_b = new int[] { field_149264_b[index] };
        single.field_149265_c = new int[] { field_149265_c[index] };
        single.field_149262_d = new int[] { field_149262_d[index] };
        single.field_149260_f = new byte[][] { field_149260_f[index] };
        single.field_149267_h = field_149267_h;
        return packet;
    }
}
