package com.wahfl2.bobbert;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = Bobbert.MODID)
@Config.LangKeyPattern(pattern = "%mod.%cat.%field")
public class BobbertConfig {

    @Config.Comment("Cache chunks and show them outside the server's view distance.")
    @Config.RequiresWorldRestart
    public static boolean enabled = true;

    @Config.Comment("Do not draw the special models of block entities (e.g. chests) in chunks that were loaded from the cache.\nTheir normal block faces are always drawn, and they are never ticked.\n\nEnabled by default because the render distance for block entities is usually smaller than the server-view distance anyway.")
    @Config.RequiresWorldRestart
    public static boolean noBlockEntities = true;

    @Config.Comment("Delays the unloading of chunks which are outside your view distance.\nSaves you from having to reload all chunks when leaving the area for a short moment (e.g. cut scenes).\nDoes not work across dimensions.")
    public static int unloadDelaySecs = 60;

    @Config.Comment("Unpacks the chunks that the server sends together over several frames instead of all in one, which stutters.\nWorks without cached chunks too.")
    public static boolean spreadArrivingChunks = true;

    @Config.Comment("Also cache the chunks around you when you change dimension or leave the server, not only those that you move away from.")
    public static boolean cacheOnLeave = true;

    @Config.Comment("Deletes the parts of a cache that were not updated for this many days, when you enter that dimension.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0)
    public static int deleteAfterDays = 0;

    @Config.Comment("When the cache of a dimension is bigger than this, deletes the parts that were not updated for the longest time until it fits, when you enter that dimension.\nIn megabytes.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0)
    public static int maxCacheMegabytes = 0;

    @Config.Comment("The highest render distance that you can choose in the video settings, in chunks.\nEvery chunk in range takes memory: 64 has four times as many as 32.")
    @Config.RangeInt(min = 32, max = 96)
    @Config.RequiresMcRestart
    public static int maxRenderDistance = 64;

    @Config.Comment("Overwrites the view-distance of the integrated server.\nThis allows Bobby to be useful in Singleplayer.\n\nDisabled when at 0.\nBobby is active in singleplayer only if this is enabled.\nRequires re-log to en-/disable.")
    @Config.RangeInt(min = 0)
    public static int viewDistanceOverwrite = 0;
}
