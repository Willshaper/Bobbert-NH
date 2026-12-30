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

    @Config.Comment("The Particle Generators of Draconic Evolution keep running in chunks from the cache when they are closer than this, with their beams and cores. They stay as they were when you last saw them.\nAlso how far away you see the particles of all others, which is 16 chunks without this. In chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int particleGeneratorDistance = 32;

    @Config.Comment("Delays the unloading of chunks which are outside your view distance.\nSaves you from having to reload all chunks when leaving the area for a short moment (e.g. cut scenes).\nDoes not work across dimensions.")
    public static int unloadDelaySecs = 60;

    @Config.Comment("Unpacks the chunks that the server sends together over several frames instead of all in one, which stutters.\nWorks without cached chunks too.")
    public static boolean spreadArrivingChunks = true;

    @Config.Comment("Also cache the chunks around you when you change dimension or leave the server, not only those that you move away from.")
    public static boolean cacheOnLeave = true;

    @Config.Comment("Deletes the parts of a cache that were not updated for this many days, when you enter that dimension.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0)
    public static int deleteAfterDays = 0;

    @Config.Comment("When everything that is saved for a server, in all dimensions together, is bigger than this, deletes the parts that were not updated for the longest time until it fits.\nChecked when you join and when you change dimension.\nIn megabytes.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0)
    public static int maxCacheMegabytes = 0;

    @Config.Comment("Shows the deep underground of saved chunks that are farther away than this as plain stone, which saves memory.\nIn chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int simpleUndergroundDistance = 8;

    @Config.Comment("Leaves out grass, flowers and the leaves inside of trees that are farther away than this.\nThe graphics card has less to draw that way. In chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int simplePlantsDistance = 16;

    @Config.Comment("Better Foliage does not change blocks that are farther away than this.\nThe graphics card has less to draw that way. Does nothing without Better Foliage. In chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int betterFoliageDistance = 16;

    @Config.Comment("Lets plants and what Better Foliage adds fade out over the last four chunks before the two distances above, instead of popping in.\nLooks best together with steadyDistance. Needs Angelica. Not with shader packs.")
    public static boolean fadeFoliage = true;

    @Config.Comment("Shows the average of several frames for terrain that is farther away than this, which removes the patterns and the flickering of blocks that are smaller than a pixel.\nNeeds Angelica. Not with shader packs. In chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int steadyDistance = 8;

    @Config.Comment("Better Foliage has a texture with a single pixel, which turns off the mipmaps of all blocks, also when they are on in the video settings.\nThis keeps them on, which makes distant terrain a little smoother, mostly with simpleTexturesDistance. Used the next time that the game starts.")
    public static boolean keepMipmaps = true;

    @Config.Comment("Draws terrain in another order with shader packs, so that the graphics card works on fewer pixels that are hidden behind others.\nLooks the same. It measures now and then whether this helps where you are. Does less with the SDL_GPU renderer, which cannot measure that. Needs Angelica.")
    public static boolean fasterShaderPacks = true;

    @Config.Comment("Shader packs that are made from Complementary read block textures many times for each pixel. This reads them only once for terrain that is farther away than this, which looks almost the same.\nDoes nothing with other packs. Needs Angelica. In chunks.\n\nDisabled when at 0.")
    @Config.RangeInt(min = 0, max = 96)
    public static int simpleTexturesDistance = 8;

    @Config.Comment("How many times as many pieces of terrain Angelica prepares per frame.\nAt about 60 fps, 2 to 4 makes distant terrain appear two to four times sooner. Above 120 fps it hardly helps, and frames take longer while terrain appears.\nUsed the next time that you join a world.")
    @Config.RangeInt(min = 1, max = 8)
    public static int terrainSpeed = 1;

    @Config.Comment("The highest render distance that you can choose in the video settings, in chunks.\nEvery chunk in range takes memory: 64 has four times as many as 32.")
    @Config.RangeInt(min = 32, max = 96)
    @Config.RequiresMcRestart
    public static int maxRenderDistance = 64;

    @Config.Comment("Overwrites the view-distance of the integrated server.\nThis allows Bobby to be useful in Singleplayer.\n\nDisabled when at 0.\nBobby is active in singleplayer only if this is enabled.\nRequires re-log to en-/disable.")
    @Config.RangeInt(min = 0)
    public static int viewDistanceOverwrite = 0;
}
