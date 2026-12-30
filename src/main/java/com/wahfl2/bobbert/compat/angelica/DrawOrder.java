package com.wahfl2.bobbert.compat.angelica;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import com.gtnewhorizons.angelica.glsm.backend.BackendManager;

/**
 * Finds out whether drawing plants and leaves in two steps is faster where the player is now. It is in a landscape, but
 * not between machines, where hardly anything is behind something else.
 */
public class DrawOrder {

    private static final int FRAMES_BETWEEN = 120;
    /** Half of them with each way of drawing. */
    private static final int SAMPLES = 8;
    /** The other way has to be this much faster, so that it does not change all the time. */
    private static final double MARGIN = 0.97;

    /** The SDL_GPU renderer of Angelica has no such timers, and two steps are clearly slower between machines there. */
    private static final boolean CAN_MEASURE = BackendManager.RENDER_BACKEND.getName()
        .startsWith("OpenGL");
    private static final int[] QUERIES = new int[SAMPLES * 2];
    private static boolean depthFirst = true;
    /** -1 while nothing is measured, {@link #SAMPLES} while the graphics card is not done yet. */
    private static int sample = -1;
    private static int frame = FRAMES_BETWEEN;
    private static boolean measuring;

    /** @return whether this frame should be drawn in two steps */
    public static boolean begin() {
        if (!CAN_MEASURE) return false;
        if (sample == SAMPLES) decide();
        if (sample < 0 && ++frame >= FRAMES_BETWEEN) sample = 0;
        measuring = sample >= 0 && sample < SAMPLES;
        if (!measuring) return depthFirst;
        setTime(sample * 2);
        return sample % 2 == 0;
    }

    public static void end() {
        if (!measuring) return;
        setTime(sample * 2 + 1);
        sample++;
        measuring = false;
    }

    private static void setTime(int index) {
        if (QUERIES[index] == 0) QUERIES[index] = GL15.glGenQueries();
        GL33.glQueryCounter(QUERIES[index], GL33.GL_TIMESTAMP);
    }

    private static void decide() {
        // Waiting for the graphics card would take longer than what this saves
        if (GL15.glGetQueryObjecti(QUERIES[QUERIES.length - 1], GL15.GL_QUERY_RESULT_AVAILABLE) == 0) return;
        long twoSteps = 0, oneStep = 0;
        for (int i = 0; i < SAMPLES; i++) {
            long time = getTime(i * 2 + 1) - getTime(i * 2);
            if (i % 2 == 0) twoSteps += time;
            else oneStep += time;
        }
        depthFirst = depthFirst ? oneStep > twoSteps * MARGIN : twoSteps < oneStep * MARGIN;
        sample = -1;
        frame = 0;
    }

    private static long getTime(int index) {
        return GL33.glGetQueryObjectui64(QUERIES[index], GL15.GL_QUERY_RESULT);
    }
}
