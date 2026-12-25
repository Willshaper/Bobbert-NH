package com.wahfl2.bobbert;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

/** Not in {@link BobbertConfig}: every field in there is an option. */
public class RenderDistance {

    /** The maximum without this mod. */
    private static final int NORMAL_MAX = 32;

    private static boolean configLoaded;

    /** Reads the options. The game settings need them long before the mods load. */
    public static void loadConfig() {
        if (configLoaded) return;
        configLoaded = true;
        try {
            ConfigurationManager.registerConfig(BobbertConfig.class);
        } catch (ConfigException e) {
            throw new RuntimeException(e);
        }
    }

    public static float raiseMaximum(float max) {
        loadConfig();
        return BobbertConfig.enabled ? Math.max(max, BobbertConfig.maxRenderDistance) : max;
    }

    /** For everything that must not notice a longer distance. */
    public static int limit(int distance) {
        return Math.min(distance, NORMAL_MAX);
    }

    public static float limitBlocks(float distance) {
        return Math.min(distance, NORMAL_MAX * 16);
    }
}
