package com.wahfl2.bobbert.compat;

import net.irisshaders.iris.api.v0.IrisApi;

public class ShaderPackCompat {

    /** Whether one is on. It draws the world in its own way. */
    public static boolean isActive() {
        return IrisApi.getInstance()
            .isShaderPackInUse();
    }
}
