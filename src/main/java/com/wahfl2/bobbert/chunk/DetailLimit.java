package com.wahfl2.bobbert.chunk;

import java.util.Arrays;

import net.minecraft.client.Minecraft;

/**
 * A distance in chunks from which on some detail is left out. Remembers which chunks were drawn with or without it, to
 * draw them again when that is no longer right.
 */
class DetailLimit {

    /** Going back and forth should not draw everything again and again. */
    private static final int MARGIN = 4;
    /** More than twice the largest view distance. */
    private static final int SIZE = 256;

    private final boolean[] with = new boolean[SIZE * SIZE], without = new boolean[SIZE * SIZE];
    /** Zero when there is no limit. */
    private volatile int distance;
    private volatile int centerX, centerZ;

    private static int getIndex(int x, int z) {
        return (x & SIZE - 1) * SIZE + (z & SIZE - 1);
    }

    int getDistance() {
        return distance;
    }

    /** @return whether it is another one, so that everything has to be drawn again */
    boolean setDistance(int newDistance) {
        if (newDistance == distance) return false;
        distance = newDistance;
        Arrays.fill(with, false);
        Arrays.fill(without, false);
        return true;
    }

    private boolean isFar(int x, int z) {
        int limit = distance;
        return limit > 0 && Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) > limit;
    }

    boolean isLeftOut(int x, int z) {
        return without[getIndex(x, z)] && isFar(x, z);
    }

    /** @return whether to leave out the detail that was found in the chunk */
    boolean leaveOut(int x, int z) {
        boolean far = isFar(x, z);
        (far ? without : with)[getIndex(x, z)] = true;
        return far;
    }

    void move(int newCenterX, int newCenterZ, boolean redraw) {
        centerX = newCenterX;
        centerZ = newCenterZ;
        int limit = distance;
        if (limit <= 0 || !redraw) return;
        for (int dx = -SIZE / 2; dx < SIZE / 2; dx++) {
            for (int dz = -SIZE / 2; dz < SIZE / 2; dz++) {
                int away = Math.max(Math.abs(dx), Math.abs(dz));
                boolean[] outdated = away <= limit ? without : away > limit + MARGIN ? with : null;
                int index = getIndex(newCenterX + dx, newCenterZ + dz);
                if (outdated == null || !outdated[index]) continue;
                outdated[index] = false;
                redraw(newCenterX + dx, newCenterZ + dz);
            }
        }
    }

    /** Without the chunks around it, which the renderer would add for a block at the edge. */
    private static void redraw(int x, int z) {
        Minecraft.getMinecraft().theWorld
            .markBlockRangeForRenderUpdate(x * 16 + 1, 0, z * 16 + 1, x * 16 + 14, 256, z * 16 + 14);
    }
}
