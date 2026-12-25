package com.wahfl2.bobbert.chunk;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Replaces the sections of a chunk that can't be seen from far away with solid stone. All chunks share that one, so it
 * takes no memory, and unlike a missing section it leaves no hole.
 */
class Underground {

    /** More open than this is a big cave that somebody may look into. */
    private static final int MAX_OPEN = 4096 / 3;
    private static final int COLUMNS = 16 * 16;

    private static final ExtendedBlockStorage[] SOLID = new ExtendedBlockStorage[16];

    /** @return a bit mask of the hidden sections. Can be called on any thread. */
    static int findHidden(Chunk chunk) {
        if (chunk.worldObj.provider.hasNoSky) return 0;
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        int lowestSurface = findLowestSurface(sections);
        int hidden = 0;
        for (int i = 0; i < sections.length && (i << 4) + 15 < lowestSurface; i++) {
            ExtendedBlockStorage section = sections[i];
            if (section != null && !(section instanceof SolidSection)
                && EmptyArrays.isEmpty(section.getSkylightArray())
                && isMostlySolid(section)) {
                hidden |= 1 << i;
            }
        }
        return hidden;
    }

    /** The lowest of the highest opaque blocks of each column, so that the bottom of an ocean is not underground. */
    private static int findLowestSurface(ExtendedBlockStorage[] sections) {
        int[] surface = new int[COLUMNS];
        Arrays.fill(surface, -1);
        int missing = COLUMNS, lowest = -1;
        for (int y = (sections.length << 4) - 1; y >= 0 && missing > 0; y--) {
            ExtendedBlockStorage section = sections[y >> 4];
            if (section == null) {
                y &= ~15;
                continue;
            }
            for (int column = 0; column < COLUMNS; column++) {
                if (surface[column] >= 0) continue;
                if (isOpaque(section.getBlockByExtId(column & 15, y & 15, column >> 4))) {
                    surface[column] = y;
                    lowest = y;
                    missing--;
                }
            }
        }
        return missing > 0 ? -1 : lowest;
    }

    private static boolean isMostlySolid(ExtendedBlockStorage section) {
        int open = 0;
        boolean opaque = false;
        BlockRuns runs = new BlockRuns(section);
        for (int i = 0; i < 4096; i++) {
            if (!runs.isSameAsBefore(i)) opaque = isOpaque(section.getBlockByExtId(i & 15, i >> 8, i >> 4 & 15));
            if (!opaque && ++open > MAX_OPEN) return false;
        }
        return true;
    }

    private static boolean isOpaque(Block block) {
        return block != null && BlockTraits.of(block).opaque;
    }

    /** Has to be on the client thread once the chunk is shown. */
    static void hide(Chunk chunk, int hidden) {
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        for (int i = 0; i < sections.length; i++) {
            if ((hidden >> i & 1) != 0) sections[i] = getSolid(i);
        }
        chunk.chunkTileEntityMap.keySet()
            .removeIf(pos -> (hidden >> (((ChunkPosition) pos).chunkPosY >> 4) & 1) != 0);
    }

    /** @return a bit mask of the sections that were replaced */
    static int getHidden(Chunk chunk) {
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        int hidden = 0;
        for (int i = 0; i < sections.length; i++) {
            if (sections[i] instanceof SolidSection) hidden |= 1 << i;
        }
        return hidden;
    }

    static NBTTagList withoutHidden(NBTTagList tileEntities, int hidden) {
        if (hidden == 0) return tileEntities;
        NBTTagList visible = new NBTTagList();
        for (int i = 0; i < tileEntities.tagCount(); i++) {
            NBTTagCompound tag = tileEntities.getCompoundTagAt(i);
            if ((hidden >> (tag.getInteger("y") >> 4) & 1) == 0) visible.appendTag(tag);
        }
        return visible;
    }

    private static synchronized ExtendedBlockStorage getSolid(int index) {
        if (SOLID[index] == null) SOLID[index] = new SolidSection(index << 4);
        return SOLID[index];
    }

    /** Can't be changed, as that would change all chunks. */
    static class SolidSection extends ExtendedBlockStorage {

        private SolidSection(int y) {
            super(y, true);
            for (int i = 0; i < 4096; i++) {
                super.func_150818_a(i & 15, i >> 8, i >> 4 & 15, Blocks.stone);
            }
        }

        @Override
        public void func_150818_a(int x, int y, int z, Block block) {}

        @Override
        public void setExtBlockMetadata(int x, int y, int z, int metadata) {}

        @Override
        public void setExtSkylightValue(int x, int y, int z, int light) {}

        @Override
        public void setExtBlocklightValue(int x, int y, int z, int light) {}
    }
}
