package com.wahfl2.bobbert.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.joml.Matrix4d;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import com.wahfl2.bobbert.BobbertConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Where blocks are smaller than a pixel, each pixel shows only one of the several that it covers, and rows of blocks
 * become patterns that aren't there. This draws distant terrain a different fraction of a pixel aside in every frame,
 * and shows the average, which has a bit of every block. Pixels are followed to where they were in the last frame.
 */
public class DistanceSteadier extends ScreenEffect {

    private static final int FRAMES = 16;
    private static final float[] NO_SHIFT = new float[4];
    /** Averaging is in full effect after this many blocks. Only then the terrain begins to be shifted, over as many. */
    private static final float TRANSITION = 16;

    private static final String AVERAGE = COMMON + "uniform sampler2D history;\n"
        + "uniform mat4 toLast;\n"
        + "uniform float share;\n"
        // Catmull-Rom, as the picture would become more blurred with every frame of a movement otherwise
        + "vec4 getHistory(vec2 at) {\n"
        + "    vec2 place = at / pixel;\n"
        + "    vec2 center = floor(place - 0.5) + 0.5;\n"
        + "    vec2 f = place - center;\n"
        + "    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));\n"
        + "    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);\n"
        + "    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));\n"
        + "    vec2 w3 = f * f * (-0.5 + 0.5 * f);\n"
        + "    vec2 w12 = w1 + w2;\n"
        + "    vec2 p0 = (center - 1.0) * pixel;\n"
        + "    vec2 p12 = (center + w2 / w12) * pixel;\n"
        + "    vec2 p3 = (center + 2.0) * pixel;\n"
        + "    vec4 sum = texture2D(history, vec2(p12.x, p0.y)) * w12.x * w0.y\n"
        + "        + texture2D(history, vec2(p0.x, p12.y)) * w0.x * w12.y\n"
        + "        + texture2D(history, p12) * w12.x * w12.y\n"
        + "        + texture2D(history, vec2(p3.x, p12.y)) * w3.x * w12.y\n"
        + "        + texture2D(history, vec2(p12.x, p3.y)) * w12.x * w3.y;\n"
        + "    return sum / (w12.x * w0.y + w0.x * w12.y + w12.x * w12.y + w3.x * w12.y + w12.x * w3.y);\n"
        + "}\n"
        + "void main() {\n"
        + "    float depthHere = texture2D(depth, position).r;\n"
        + "    float strength = smoothstep(start, start + " + TRANSITION + ", toDistance(depthHere));\n"
        + "    if (strength <= 0.0) {\n"
        + "        gl_FragColor = vec4(0.0);\n"
        + "        return;\n"
        + "    }\n"
        + "    vec3 now = texture2D(picture, position).rgb;\n"
        + "    vec3 low = now, high = now;\n"
        + "    float closest = depthHere;\n"
        + "    for (int x = -1; x <= 1; x++) {\n"
        + "        for (int y = -1; y <= 1; y++) {\n"
        + "            vec2 at = position + vec2(float(x), float(y)) * pixel;\n"
        + "            float depthThere = texture2D(depth, at).r;\n"
        + "            if (toDistance(depthThere) < start) continue;\n"
        + "            closest = min(closest, depthThere);\n"
        + "            vec3 color = texture2D(picture, at).rgb;\n"
        + "            low = min(low, color);\n"
        + "            high = max(high, color);\n"
        + "        }\n"
        + "    }\n"
        + "    vec4 last = toLast * vec4(vec3(position, closest) * 2.0 - 1.0, 1.0);\n"
        + "    vec2 lastPosition = last.xy / last.w * 0.5 + 0.5;\n"
        + "    vec3 average = now;\n"
        + "    if (lastPosition == clamp(lastPosition, 0.0, 1.0)) {\n"
        // What was close in the last frame is missing there
        + "        vec4 before = getHistory(lastPosition);\n"
        + "        if (before.a > 0.5) average = mix(clamp(before.rgb / before.a, low, high), now, share);\n"
        + "    }\n"
        + "    gl_FragColor = vec4(mix(now, average, strength), 1.0);\n"
        + "}\n";
    private static final String SHOW = COMMON + "uniform sampler2D history;\n"
        + "void main() {\n"
        + "    vec4 color = texture2D(history, position);\n"
        + "    if (color.a < 0.5) discard;\n"
        + "    gl_FragColor = color;\n"
        + "}\n";
    /** How much of the average the newest frame is. */
    private static final float SHARE = 0.08F;

    private static DistanceSteadier instance;

    private final FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
    private final int[] history = new int[2];
    private int averageProgram, showProgram, framebuffer;
    private int frame;
    private float[] shift = NO_SHIFT;

    /** World to screen in the last frame, or null to begin again. */
    private Matrix4d last;
    private World lastWorld;
    private double lastX, lastY, lastZ;

    public DistanceSteadier() {
        instance = this;
    }

    /** How far to move distant terrain on the screen, where that begins and how fast it increases. */
    public static float[] getShift() {
        return instance != null && instance.isOn() ? instance.shift : NO_SHIFT;
    }

    private boolean isOn() {
        return BobbertConfig.steadyDistance > 0 && canRun();
    }

    @Override
    void resize() {
        last = null;
        for (int i = 0; i < history.length; i++) {
            GL11.glDeleteTextures(history[i]);
            history[i] = createTexture(GL30.GL_RGBA16F, GL11.GL_RGBA, GL11.GL_FLOAT, GL11.GL_LINEAR);
        }
    }

    /** Before other mods draw their markers. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!isOn()) {
            last = null;
            shift = NO_SHIFT;
            return;
        }
        if (averageProgram == 0) {
            if (!OpenGlHelper.framebufferSupported) {
                fail("no framebuffers");
                return;
            }
            averageProgram = createProgram(AVERAGE);
            showProgram = createProgram(SHOW);
            framebuffer = OpenGlHelper.func_153165_e();
            if (!canRun()) return;
        }

        begin();
        Matrix4d toLast = findMovement(event.partialTicks);
        int target = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int from = history[frame & 1], to = history[frame + 1 & 1];
        OpenGlHelper.func_153171_g(GL30.GL_FRAMEBUFFER, framebuffer);
        OpenGlHelper.func_153188_a(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, to, 0);
        GL11.glColorMask(true, true, true, true);
        bind(HISTORY_UNIT, from);
        use(averageProgram, BobbertConfig.steadyDistance);
        GL20.glUniform1f(GL20.glGetUniformLocation(averageProgram, "share"), toLast == null ? 1 : SHARE);
        matrix.clear();
        (toLast == null ? new Matrix4d() : toLast).get(matrix);
        GL20.glUniformMatrix4(GL20.glGetUniformLocation(averageProgram, "toLast"), false, matrix);
        draw();

        OpenGlHelper.func_153171_g(GL30.GL_FRAMEBUFFER, target);
        GL11.glColorMask(true, true, true, false);
        bind(HISTORY_UNIT, to);
        use(showProgram, BobbertConfig.steadyDistance);
        draw();
        bind(HISTORY_UNIT, 0);
        end();

        frame++;
        int number = frame % FRAMES + 1;
        shift = new float[] { (getHalton(number, 2) * 2 - 1) / width, (getHalton(number, 3) * 2 - 1) / height,
            BobbertConfig.steadyDistance * 16 + TRANSITION, 1 / TRANSITION };
        TerrainShader.nextFrame();
    }

    /** @return what takes places on the screen to where they were in the last frame, or null if there was none */
    private Matrix4d findMovement(float partialTicks) {
        EntityLivingBase viewer = Minecraft.getMinecraft().renderViewEntity;
        double x = viewer.lastTickPosX + (viewer.posX - viewer.lastTickPosX) * partialTicks;
        double y = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * partialTicks;
        double z = viewer.lastTickPosZ + (viewer.posZ - viewer.lastTickPosZ) * partialTicks;
        matrix.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix);
        Matrix4d now = new Matrix4d().set(projection)
            .mul(new Matrix4d().set(matrix));
        Matrix4d toLast = null;
        if (last != null && lastWorld == viewer.worldObj) {
            toLast = new Matrix4d(last).translate(x - lastX, y - lastY, z - lastZ)
                .mul(new Matrix4d(now).invert());
        }
        last = now;
        lastWorld = viewer.worldObj;
        lastX = x;
        lastY = y;
        lastZ = z;
        return toLast;
    }

    /** Numbers between 0 and 1 that are spread evenly, however many of them are used. */
    private static float getHalton(int index, int base) {
        float result = 0, part = 1;
        for (int i = index; i > 0; i /= base) {
            part /= base;
            result += part * (i % base);
        }
        return result;
    }
}
