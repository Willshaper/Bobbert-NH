package com.wahfl2.bobbert.client;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.compat.LoadedMods;
import com.wahfl2.bobbert.compat.ShaderPackCompat;

/** Changes the finished picture of the world, depending on how far away each pixel is. */
abstract class ScreenEffect {

    /** The texture units 2 and 3 are used by neither the game nor the light map. */
    private static final String[] TEXTURES = { "picture", null, "depth", "history" };
    static final int HISTORY_UNIT = GL13.GL_TEXTURE3;
    private static final int DEPTH_UNIT = GL13.GL_TEXTURE2;

    private static final String VERTEX = "#version 120\n" + "varying vec2 position;\n"
        + "void main() {\n"
        + "    position = gl_Vertex.xy * 0.5 + 0.5;\n"
        + "    gl_Position = vec4(gl_Vertex.xy, 0.0, 1.0);\n"
        + "}\n";
    /** What every fragment shader starts with. */
    static final String COMMON = "#version 120\n" + "varying vec2 position;\n"
        + "uniform sampler2D picture;\n"
        + "uniform sampler2D depth;\n"
        + "uniform vec2 pixel;\n"
        + "uniform vec2 projection;\n"
        + "uniform float start;\n"
        + "float toDistance(float depthThere) {\n"
        + "    return projection.y / (depthThere * 2.0 - 1.0 + projection.x);\n"
        + "}\n";

    final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    int width, height;
    private boolean failed;
    private int picture, depth;
    private int lastTexture;

    boolean canRun() {
        return !failed && !(LoadedMods.ANGELICA && ShaderPackCompat.isActive());
    }

    /** Called when the size of the window has changed. */
    void resize() {}

    /** Copies the picture, and prepares for {@link #draw}. */
    void begin() {
        lastTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        copyPicture();
        projection.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDepthMask(false);
    }

    void end() {
        GL20.glUseProgram(0);
        GL11.glPopAttrib();
        bind(DEPTH_UNIT, 0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, lastTexture);
    }

    void use(int program, int startChunks) {
        GL20.glUseProgram(program);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "pixel"), 1F / width, 1F / height);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "projection"), projection.get(10), projection.get(14));
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "start"), startChunks * 16F);
    }

    /** Covers the whole screen. */
    static void draw() {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertex(-1, -1, 0);
        tessellator.addVertex(1, -1, 0);
        tessellator.addVertex(1, 1, 0);
        tessellator.addVertex(-1, 1, 0);
        tessellator.draw();
    }

    static void bind(int unit, int texture) {
        GL13.glActiveTexture(unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private void copyPicture() {
        Minecraft client = Minecraft.getMinecraft();
        if (width != client.displayWidth || height != client.displayHeight) {
            width = client.displayWidth;
            height = client.displayHeight;
            GL11.glDeleteTextures(picture);
            GL11.glDeleteTextures(depth);
            picture = createTexture(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, GL11.GL_NEAREST);
            depth = createTexture(GL14.GL_DEPTH_COMPONENT24, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, GL11.GL_NEAREST);
            resize();
        }
        GL13.glActiveTexture(DEPTH_UNIT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depth);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, picture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
    }

    int createTexture(int internalFormat, int format, int type, int filter) {
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(
            GL11.GL_TEXTURE_2D,
            0,
            internalFormat,
            width,
            height,
            0,
            format,
            type,
            (ByteBuffer) null);
        return texture;
    }

    void fail(String reason) {
        Bobbert.LOG.warn("{} does not work here: {}", getClass().getSimpleName(), reason);
        failed = true;
    }

    /** Check {@link #canRun} before using it. */
    int createProgram(String fragment) {
        int program = GL20.glCreateProgram();
        for (int type : new int[] { GL20.GL_VERTEX_SHADER, GL20.GL_FRAGMENT_SHADER }) {
            int shader = GL20.glCreateShader(type);
            GL20.glShaderSource(shader, type == GL20.GL_VERTEX_SHADER ? VERTEX : fragment);
            GL20.glCompileShader(shader);
            if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
                fail(GL20.glGetShaderInfoLog(shader, 4096));
            }
            GL20.glAttachShader(program, shader);
            GL20.glDeleteShader(shader);
        }
        GL20.glLinkProgram(program);
        if (failed) return program;
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            fail(GL20.glGetProgramInfoLog(program, 4096));
            return program;
        }
        GL20.glUseProgram(program);
        for (int unit = 0; unit < TEXTURES.length; unit++) {
            if (TEXTURES[unit] != null) GL20.glUniform1i(GL20.glGetUniformLocation(program, TEXTURES[unit]), unit);
        }
        GL20.glUseProgram(0);
        return program;
    }
}
