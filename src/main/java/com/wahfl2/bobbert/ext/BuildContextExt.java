package com.wahfl2.bobbert.ext;

import net.minecraft.block.Block;

public interface BuildContextExt {

    /** Has to be called before the faces of a block are added. */
    void bobbert$setBlock(Block block);
}
