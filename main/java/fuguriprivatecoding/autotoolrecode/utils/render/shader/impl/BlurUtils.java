package fuguriprivatecoding.autotoolrecode.utils.render.shader.impl;

import fuguriprivatecoding.autotoolrecode.module.Modules;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.Blur;
import fuguriprivatecoding.autotoolrecode.utils.interfaces.Imports;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.GaussianKernel;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.Shader;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.Shaders;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.nio.FloatBuffer;

public class BlurUtils implements Imports {

    private static final int OUTPUT_SCALE = 4;

    private static final boolean INPUT_DEPTH = true;

    private final static Shader program = Shaders.gaussianBlur;

    private static Framebuffer inputFramebuffer;
    private static Framebuffer outputFramebuffer;

    private static final FloatBuffer weightsBuffer = BufferUtils.createFloatBuffer(64);
    private static final FloatBuffer offsetsBuffer = BufferUtils.createFloatBuffer(64);
    private static int lastRadius = -1;

    private static boolean hasContent;
    private static Blur blur;

    public static void startWrite() {
        ensureBuffers();
        hasContent = true;
        inputFramebuffer.bindFramebuffer(true);
    }

    public static void stopWrite() {
        mc.getFramebuffer().bindFramebuffer(true);
    }

    public static void draw() {
        if (!hasContent) return;
        hasContent = false;

        if (blur == null) blur = Modules.getInstance().getModule(Blur.class);

        if (!Display.isActive() || !Display.isVisible() || !blur.isToggled()) {
            clearBuffers();
            return;
        }

        final int radius = blur.radius.getValue();
        if (radius <= 0) {
            clearBuffers();
            return;
        }

        ensureBuffers();

        final float offset1 = blur.offset1.getValue();
        final float offset2 = blur.offset2.getValue();
        final Framebuffer main = mc.getFramebuffer();

        program.start();
        updateKernel(radius);
        program.uniform("u_texel_size", 1.0F / mc.displayWidth, 1.0F / mc.displayHeight);

        program.uniform("u_composite", 0);
        program.uniform("u_direction", offset1, 0.0F);
        outputFramebuffer.bindFramebuffer(true);

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.0F);

        main.setFramebufferFilter(GL11.GL_LINEAR);
        main.bindFramebufferTexture();
        Shader.drawQuad();
        main.setFramebufferFilter(GL11.GL_NEAREST);

        main.bindFramebuffer(true);
        program.uniform("u_composite", 1);
        program.uniform("u_direction", 0.0F, offset2);
        outputFramebuffer.bindFramebufferTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE20);
        inputFramebuffer.bindFramebufferTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        Shader.drawQuad();
        GlStateManager.disableBlend();

        Shader.stop();

        clearBuffers();
    }

    private static void updateKernel(int radius) {
        if (radius == lastRadius) return;
        lastRadius = radius;

        GaussianKernel gaussianKernel = new GaussianKernel(radius);
        gaussianKernel.compute();

        final float[] kernel = gaussianKernel.getKernel();
        final int n = Math.min(kernel.length, 128);
        if (n == 0) return;

        float total = kernel[0];
        for (int f = 1; f < n; f++) total += 2.0F * kernel[f];
        final float norm = total > 0.0F ? 1.0F / total : 1.0F;

        weightsBuffer.clear();
        offsetsBuffer.clear();
        int count = 0;
        for (int f = 1; f < n; f += 2) {
            final float w1 = kernel[f] * norm;
            if (f + 1 < n) {
                final float w2 = kernel[f + 1] * norm;
                final float w = w1 + w2;
                weightsBuffer.put(w);
                offsetsBuffer.put(w > 0.0F ? (f * w1 + (f + 1) * w2) / w : f);
            } else {
                weightsBuffer.put(w1);
                offsetsBuffer.put(f);
            }
            count++;
        }
        weightsBuffer.flip();
        offsetsBuffer.flip();

        program.uniform("u_count", count);
        program.uniform("u_center", kernel[0] * norm);
        program.uniform("u_weights", weightsBuffer);
        program.uniform("u_offsets", offsetsBuffer);
        program.uniform("u_diffuse_sampler", 0);
        program.uniform("u_other_sampler", 20);
    }

    private static void ensureBuffers() {
        final int w = mc.displayWidth;
        final int h = mc.displayHeight;
        final int ow = Math.max(1, w / OUTPUT_SCALE);
        final int oh = Math.max(1, h / OUTPUT_SCALE);

        if (inputFramebuffer == null || inputFramebuffer.framebufferWidth != w || inputFramebuffer.framebufferHeight != h) {
            if (inputFramebuffer != null) inputFramebuffer.deleteFramebuffer();
            inputFramebuffer = new Framebuffer(w, h, INPUT_DEPTH);
            inputFramebuffer.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
            inputFramebuffer.framebufferClear();
            mc.getFramebuffer().bindFramebuffer(true);
        }

        if (outputFramebuffer == null || outputFramebuffer.framebufferWidth != ow || outputFramebuffer.framebufferHeight != oh) {
            if (outputFramebuffer != null) outputFramebuffer.deleteFramebuffer();
            outputFramebuffer = new Framebuffer(ow, oh, false);
            outputFramebuffer.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
            outputFramebuffer.setFramebufferFilter(GL11.GL_LINEAR);
            outputFramebuffer.framebufferClear();
            mc.getFramebuffer().bindFramebuffer(true);
        }
    }

    private static void clearBuffers() {
        if (inputFramebuffer != null) inputFramebuffer.framebufferClear();
        if (outputFramebuffer != null) outputFramebuffer.framebufferClear();
        mc.getFramebuffer().bindFramebuffer(true);
    }
}