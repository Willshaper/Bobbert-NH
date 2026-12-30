package com.wahfl2.bobbert.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What is changed in the shaders with which a shader pack draws terrain, to give the graphics card less to do. */
public class PackTerrainShader {

    private static final Pattern HEAD = Pattern.compile("#version[^\\n]*\\n(\\s*#extension[^\\n]*\\n)*");
    private static final Pattern OUTPUT = Pattern.compile("(layout\\s*\\([^)]*\\)\\s*)?\\bout(\\s+\\w+\\s+\\w+\\s*;)");
    private static final Pattern ALPHA_TEST = Pattern.compile(
        "if\\s*\\(\\s*(!\\s*iris_alphaTestPass\\s*\\(\\s*iris_FragData0\\s*\\.\\s*a\\s*\\)|\\w+\\s*\\.\\s*a\\s*<=?\\s*[0-9.]+)\\s*\\)\\s*discard\\s*;");
    /** Complementary and the packs made from it read the texture several times for each pixel in here. */
    private static final Pattern TEXTURE_FILTER = Pattern
        .compile("vec4\\s+textureAF\\s*\\(\\s*sampler2D\\s+(\\w+)\\s*,\\s*vec2\\s+(\\w+)\\s*\\)\\s*\\{");
    /** With these, a pixel that is not seen in the end could still do something. */
    private static final Pattern SIDE_EFFECT = Pattern
        .compile("\\b(imageStore|imageAtomic\\w+|atomic\\w+|buffer|gl_FragDepth)\\b");

    /** The test keeps the graphics card from skipping hidden pixels, and solid blocks have no holes. */
    public static String withoutAlphaTest(String fragment) {
        return ALPHA_TEST.matcher(fragment)
            .replaceAll(";");
    }

    /** Reads the texture once, in the size that fits, where it is farther away than this many blocks. */
    public static String withSimpleTextures(String fragment, int distance) {
        return TEXTURE_FILTER.matcher(fragment)
            .replaceFirst(
                "$0\n vec2 bobbertX = dFdx ( $2 ) , bobbertY = dFdy ( $2 ) ;\n" + " if ( gl_FragCoord . w * "
                    + distance
                    + ".0 < 1.0 ) return textureGrad ( $1 , $2 , bobbertX , bobbertY ) ;\n");
    }

    /** Without this, two programs may put the same corner in slightly different places. */
    public static String withSamePositions(String vertex) {
        return HEAD.matcher(vertex)
            .replaceFirst("$0invariant gl_Position ;\n");
    }

    /** @return a shader that only leaves out the holes and has no colors, or null when the pack does too much in it */
    public static String getDepthOnly(String fragment) {
        if (SIDE_EFFECT.matcher(fragment)
            .find()) return null;
        Matcher outputs = OUTPUT.matcher(fragment);
        return outputs.find() ? outputs.replaceAll("$2") : null;
    }
}
