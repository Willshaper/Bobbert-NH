package com.wahfl2.bobbert.ext;

import javax.annotation.Nullable;

import com.wahfl2.bobbert.chunk.BlockTraits;

public interface BlockExt {

    @Nullable
    BlockTraits bobbert$getTraits();

    void bobbert$setTraits(BlockTraits traits);
}
