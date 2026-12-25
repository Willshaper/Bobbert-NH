package com.wahfl2.bobbert.client;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.chunk.DistantFoliage;

/** What is added to the shaders with which Angelica draws terrain. */
public class TerrainShader {

    public static final String SHIFT = "bobbert_Shift", FADE = "bobbert_Fade", FRAME = "bobbert_Frame";

    /** Over how many blocks plants fade. */
    private static final int FADE_LENGTH = 64;
    /** So far away that nothing fades. */
    private static final float NEVER = 1e9F;

    private static final String VERTEX_HEAD = "uniform vec4 bobbert_Shift;\n" + "#ifdef USE_FRAGMENT_DISCARD\n"
        + "uniform vec4 bobbert_Fade;\n"
        + "uniform float bobbert_Frame;\n"
        + "out vec2 v_BobbertFade;\n"
        + "#endif\n\n";
    private static final String VERTEX_SHIFT = "\n    gl_Position.xy += bobbert_Shift.xy * gl_Position.w\n"
        + "        * clamp((gl_Position.w - bobbert_Shift.z) * bobbert_Shift.w, 0.0, 1.0);\n";
    // The game leaves out whole chunks, in a square around the player
    private static final String VERTEX_FADE = "\n    v_BobbertFade = vec2(1.0, 0.0);\n"
        + "    if ((_material_params & 8u) != 0u) {\n"
        + "        vec2 bobbertRange = (_material_params & 1u) != 0u ? bobbert_Fade.zw : bobbert_Fade.xy;\n"
        + "        float bobbertAway = max(abs(position.x), abs(position.z));\n"
        // Which pixels are left out may only change with every frame where the average is shown
        + "        v_BobbertFade = vec2((bobbertRange.x - bobbertAway) * bobbertRange.y,\n"
        + "            gl_Position.w > bobbert_Shift.z && bobbert_Shift.w > 0.0 ? bobbert_Frame : 0.0);\n"
        + "        v_MaterialMipBias = 0.0;\n"
        + "    }\n";
    private static final String CUTOFF = "v_MaterialAlphaCutoff = _material_alpha_cutoff(_material_params);";

    private static final String FRAGMENT_HEAD = "#ifdef USE_FRAGMENT_DISCARD\n" + "in vec2 v_BobbertFade;\n"
        + "#endif\n\n";
    // Interleaved gradient noise: neighboring pixels, and the same one in the next frames, get very different values
    private static final String FRAGMENT_FADE = "#ifdef USE_FRAGMENT_DISCARD\n" + "    if (v_BobbertFade.x < 1.0) {\n"
        + "        vec2 bobbertAt = gl_FragCoord.xy + 5.588238 * floor(v_BobbertFade.y + 0.5);\n"
        + "        if (fract(52.9829189 * fract(dot(bobbertAt, vec2(0.06711056, 0.00583715)))) >= v_BobbertFade.x) discard;\n"
        + "    }\n"
        + "#endif\n";

    private static int frame;

    public static String changeVertex(String source) {
        String changed = source.replace("void main() {", VERTEX_HEAD + "void main() {")
            .replaceFirst("gl_Position = [^;]*;", "$0" + VERTEX_SHIFT)
            .replace(CUTOFF, CUTOFF + VERTEX_FADE);
        if (!changed.contains(VERTEX_SHIFT) || !changed.contains(VERTEX_FADE)) return giveUp(source);
        return changed;
    }

    public static String changeFragment(String source) {
        String changed = source.replace("void main() {", FRAGMENT_HEAD + "void main() {\n" + FRAGMENT_FADE);
        return changed.equals(source) ? giveUp(source) : changed;
    }

    private static String giveUp(String source) {
        Bobbert.LOG.warn("Unknown terrain shader, distant terrain can't be averaged or fade.");
        return source;
    }

    static void nextFrame() {
        frame = (frame + 1) % 64;
    }

    public static float getFrame() {
        return frame;
    }

    /** For Better Foliage and for plants: the distance at which nothing is left, and how much there is per block. */
    public static float[] getFade() {
        float foliage = getEnd(DistantFoliage.getBetterFoliageDistance());
        float plants = getEnd(DistantFoliage.getPlantsDistance());
        return new float[] { foliage, 1F / getLength(foliage), plants, 1F / getLength(plants) };
    }

    private static float getEnd(int chunks) {
        return chunks > 0 && BobbertConfig.fadeFoliage ? chunks * 16 : NEVER;
    }

    private static float getLength(float end) {
        return Math.min(FADE_LENGTH, end / 2);
    }
}
