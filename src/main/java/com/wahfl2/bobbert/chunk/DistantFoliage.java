package com.wahfl2.bobbert.chunk;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.world.IBlockAccess;

import com.wahfl2.bobbert.BobbertConfig;

/**
 * Draws less of the plants that are far away: they have many faces, which are smaller than a pixel from there. Apart
 * from {@link #update} everything is called by the mesh builder threads, for each block.
 */
public class DistantFoliage {

    private static final int CROSSED = 1, CROPS = 6, DOUBLE_PLANT = 40;

    private static final DetailLimit PLANTS = new DetailLimit(), BETTER_FOLIAGE = new DetailLimit();

    static void update(int centerX, int centerZ, boolean drawn) {
        boolean changed = PLANTS.setDistance(BobbertConfig.simplePlantsDistance);
        changed |= BETTER_FOLIAGE.setDistance(BobbertConfig.betterFoliageDistance);
        PLANTS.move(centerX, centerZ, !changed);
        BETTER_FOLIAGE.move(centerX, centerZ, !changed);
        if (changed && drawn) Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }

    static boolean isChanged() {
        return PLANTS.getDistance() != BobbertConfig.simplePlantsDistance
            || BETTER_FOLIAGE.getDistance() != BobbertConfig.betterFoliageDistance;
    }

    static void stop() {
        PLANTS.setDistance(0);
        BETTER_FOLIAGE.setDistance(0);
    }

    public static int getPlantsDistance() {
        return PLANTS.getDistance();
    }

    public static int getBetterFoliageDistance() {
        return BETTER_FOLIAGE.getDistance();
    }

    /** Whether the block is a plant that is too far away to be drawn. */
    public static boolean skipsPlant(IBlockAccess world, Block block, int x, int y, int z) {
        return PLANTS.getDistance() > 0 && (isPlant(block) || isInsideTree(world, block, x, y, z))
            && PLANTS.leaveOut(x >> 4, z >> 4);
    }

    /** Whether something of Better Foliage was already left out in the chunk, and still has to be. */
    public static boolean isWithoutBetterFoliage(int x, int z) {
        return BETTER_FOLIAGE.isLeftOut(x >> 4, z >> 4);
    }

    /** Called for a block that Better Foliage changes. */
    public static boolean leaveOutBetterFoliage(int x, int z) {
        return BETTER_FOLIAGE.leaveOut(x >> 4, z >> 4);
    }

    public static boolean isPlant(Block block) {
        int type = block.getRenderType();
        return type == CROSSED || type == CROPS || type == DOUBLE_PLANT;
    }

    private static boolean isInsideTree(IBlockAccess world, Block block, int x, int y, int z) {
        return block.getMaterial() == Material.leaves && covers(world, x, y - 1, z)
            && covers(world, x, y + 1, z)
            && covers(world, x - 1, y, z)
            && covers(world, x + 1, y, z)
            && covers(world, x, y, z - 1)
            && covers(world, x, y, z + 1);
    }

    private static boolean covers(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block.getMaterial() == Material.leaves || BlockTraits.of(block).opaque;
    }
}
