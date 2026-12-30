package com.wahfl2.bobbert.compat.angelica;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

import org.lwjgl.opengl.GL11;

import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.client.PackTerrainShader;

import net.coderbot.iris.celeritas.CeleritasTerrainPipeline;
import net.coderbot.iris.celeritas.IrisTerrainPass;
import net.coderbot.iris.pipeline.transform.PatchShaderType;

/** Draws the terrain of shader packs with fewer pixels that are not seen in the end. */
public class PackTerrain {

    /**
     * Plants and leaves are drawn twice: first only how far away they are, then only the colors of the pixels that are
     * in front. That is faster because the pixels of a shader pack are expensive.
     */
    public enum Part {
        EVERYTHING,
        DEPTH,
        COLORS
    }

    private static Part part = Part.EVERYTHING;
    private static boolean hasDepthProgram;
    private static boolean usedFaster;
    private static int usedDistance;

    public static Part getPart() {
        return part;
    }

    public static void setPart(Part newPart) {
        part = newPart;
    }

    public static boolean hasDepthProgram() {
        return hasDepthProgram;
    }

    public static void setHasDepthProgram(boolean value) {
        hasDepthProgram = value;
    }

    /** Whether the programs were made with other settings. */
    public static boolean isOutdated() {
        return usedFaster != BobbertConfig.fasterShaderPacks
            || usedDistance != BobbertConfig.simpleTexturesDistance;
    }

    public static void updateSettings() {
        usedFaster = BobbertConfig.fasterShaderPacks;
        usedDistance = BobbertConfig.simpleTexturesDistance;
    }

    /** Angelica sets both when it starts drawing, so this has to come after that. */
    public static void setMasks() {
        if (part == Part.DEPTH) GL11.glColorMask(false, false, false, false);
        if (part == Part.COLORS) GL11.glDepthMask(false);
    }

    public static void restoreMasks() {
        part = Part.EVERYTHING;
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
    }

    /** @return the shaders as they were, for {@link #restore} */
    public static Map<IrisTerrainPass, Map<PatchShaderType, Optional<String>>> change(
        CeleritasTerrainPipeline pipeline) {
        Map<IrisTerrainPass, Map<PatchShaderType, Optional<String>>> old = new EnumMap<>(IrisTerrainPass.class);
        for (IrisTerrainPass pass : new IrisTerrainPass[] { IrisTerrainPass.GBUFFER_SOLID,
            IrisTerrainPass.GBUFFER_CUTOUT }) {
            Map<PatchShaderType, Optional<String>> sources = getSources(pipeline, pass);
            old.put(pass, new EnumMap<>(sources));
            if (usedDistance > 0) {
                change(
                    sources,
                    PatchShaderType.FRAGMENT,
                    source -> PackTerrainShader.withSimpleTextures(source, usedDistance * 16));
            }
            // Both, because the grass on the side of a block is in the same place as the dirt
            if (usedFaster) change(sources, PatchShaderType.VERTEX, PackTerrainShader::withSamePositions);
        }
        if (usedFaster) {
            change(
                getSources(pipeline, IrisTerrainPass.GBUFFER_SOLID),
                PatchShaderType.FRAGMENT,
                PackTerrainShader::withoutAlphaTest);
        }
        return old;
    }

    /** @return whether there is one */
    public static boolean useDepthShader(CeleritasTerrainPipeline pipeline) {
        Map<PatchShaderType, Optional<String>> sources = getSources(pipeline, IrisTerrainPass.GBUFFER_CUTOUT);
        Optional<String> fragment = sources.get(PatchShaderType.FRAGMENT);
        if (!usedFaster || !fragment.isPresent()
            || sources.get(PatchShaderType.GEOMETRY)
                .isPresent())
            return false;
        String depth = PackTerrainShader.getDepthOnly(fragment.get());
        if (depth == null) return false;
        sources.put(PatchShaderType.FRAGMENT, Optional.of(depth));
        return true;
    }

    public static void restore(CeleritasTerrainPipeline pipeline,
        Map<IrisTerrainPass, Map<PatchShaderType, Optional<String>>> old) {
        old.forEach((pass, sources) -> getSources(pipeline, pass).putAll(sources));
    }

    private static Map<PatchShaderType, Optional<String>> getSources(CeleritasTerrainPipeline pipeline,
        IrisTerrainPass pass) {
        return pipeline.getPassInfo(pass)
            .sources();
    }

    private static void change(Map<PatchShaderType, Optional<String>> sources, PatchShaderType type,
        UnaryOperator<String> change) {
        sources.put(
            type,
            sources.get(type)
                .map(change));
    }
}
