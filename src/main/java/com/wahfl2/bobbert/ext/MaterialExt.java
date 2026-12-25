package com.wahfl2.bobbert.ext;

import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;

public interface MaterialExt {

    /** The same, but with the mark for the shader that this fades out before the distance from which it is left out. */
    Material bobbert$getFading(boolean plant);

    void bobbert$setMark(int mark);
}
