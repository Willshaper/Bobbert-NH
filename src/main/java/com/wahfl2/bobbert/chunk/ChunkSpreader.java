package com.wahfl2.bobbert.chunk;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Queue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.INetHandler;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;

import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.ext.ChunkBulkPacketExt;

/**
 * The server sends several chunks at once, every tick while the player moves. Unpacking them all in the same frame is a
 * visible stutter, so they are divided among the frames until the next tick. All packets behind them wait too: they
 * may be about these chunks. Whatever is left when the next tick comes is done at once, so it never piles up.
 */
public class ChunkSpreader {

    private static final float TICK_NANOS = 50_000_000F;

    private static final Deque<S26PacketMapChunkBulk> CHUNKS = new ArrayDeque<>();
    private static Queue<Packet> queue;
    private static INetHandler handler;
    /** How many packets of the queue have to be processed by the next tick. */
    private static int waiting;
    private static long lastFrame;
    private static float frameNanos = TICK_NANOS / 3;

    /** Takes over the packets from this one on, if it is worth it. */
    public static boolean start(Packet packet, Queue<Packet> received, INetHandler netHandler) {
        if (!BobbertConfig.spreadArrivingChunks || !(packet instanceof S26PacketMapChunkBulk)
            || !(netHandler instanceof NetHandlerPlayClient)
            || Minecraft.getMinecraft().thePlayer == null) {
            return false;
        }
        int size = received.size();
        if (((S26PacketMapChunkBulk) packet).func_149254_d() + countChunks(received, size) < 2) {
            return false;
        }
        queue = received;
        handler = netHandler;
        waiting = size;
        split((S26PacketMapChunkBulk) packet);
        return true;
    }

    public static boolean isActive() {
        return handler != null;
    }

    /** Runs every frame. Frames with a tick already have enough to do, and the tick does what is left. */
    public static void onFrame(boolean hasTick, float partialTicks) {
        long now = System.nanoTime();
        frameNanos += (Math.min(now - lastFrame, TICK_NANOS) - frameNanos) * 0.1F;
        lastFrame = now;
        if (hasTick || !isActive()) return;

        int chunks = CHUNKS.size() + countChunks(queue, waiting);
        if (chunks == 0) {
            finish();
            return;
        }
        int framesLeft = Math.max(1, (int) ((1 - partialTicks) * TICK_NANOS / frameNanos));
        for (int i = (chunks + framesLeft - 1) / framesLeft; i > 0 && isActive(); i--) {
            nextChunk();
        }
    }

    private static void nextChunk() {
        while (isActive() && CHUNKS.isEmpty()) {
            Packet packet = waiting-- > 0 ? queue.poll() : null;
            if (packet == null) {
                clear();
            } else if (packet instanceof S26PacketMapChunkBulk) {
                split((S26PacketMapChunkBulk) packet);
            } else {
                packet.processPacket(handler);
            }
        }
        if (isActive()) {
            CHUNKS.poll()
                .processPacket(handler);
        }
    }

    /** Does all that is still waiting. */
    public static void finish() {
        while (isActive()) {
            nextChunk();
        }
    }

    public static void clear() {
        CHUNKS.clear();
        queue = null;
        handler = null;
        waiting = 0;
    }

    private static void split(S26PacketMapChunkBulk packet) {
        for (int i = 0; i < packet.func_149254_d(); i++) {
            CHUNKS.add(((ChunkBulkPacketExt) packet).bobbert$single(i));
        }
    }

    private static int countChunks(Queue<Packet> packets, int limit) {
        int chunks = 0;
        for (Packet packet : packets) {
            if (limit-- <= 0) break;
            if (packet instanceof S26PacketMapChunkBulk) {
                chunks += ((S26PacketMapChunkBulk) packet).func_149254_d();
            }
        }
        return chunks;
    }
}
