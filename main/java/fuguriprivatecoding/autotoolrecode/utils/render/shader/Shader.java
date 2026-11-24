package fuguriprivatecoding.autotoolrecode.utils.render.shader;

import fuguriprivatecoding.autotoolrecode.utils.interfaces.Imports;
import lombok.Getter;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

@Getter
public class Shader implements Imports {
	final int programId;

	private final Map<String, Integer> locations = new HashMap<>();

	public Shader(ResourceLocation fragmentShaderDir, ResourceLocation vertexShaderDir) {
		programId = GL20.glCreateProgram();
		String vertex = convertFileToString(vertexShaderDir);
		String fragment = convertFileToString(fragmentShaderDir);

		int fragmentId = createShader(fragment, GL20.GL_FRAGMENT_SHADER, fragmentShaderDir);
		int vertexId = createShader(vertex, GL20.GL_VERTEX_SHADER, vertexShaderDir);

		GL20.glAttachShader(programId, fragmentId);
		GL20.glAttachShader(programId, vertexId);
		GL20.glLinkProgram(programId);

		if (GL20.glGetProgrami(programId, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
			System.err.println("[Shader] Link error (" + fragmentShaderDir + "):\n"
				+ GL20.glGetProgramInfoLog(programId, 4096));
		}

		GL20.glDetachShader(programId, fragmentId);
		GL20.glDetachShader(programId, vertexId);
		GL20.glDeleteShader(fragmentId);
		GL20.glDeleteShader(vertexId);
	}

	public static void drawQuad(final double x, final double y, final double width, final double height) {
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2f(0.0F, 0.0F);
		GL11.glVertex2d(x, y + height);
		GL11.glTexCoord2f(1.0F, 0.0F);
		GL11.glVertex2d(x + width, y + height);
		GL11.glTexCoord2f(1.0F, 1.0F);
		GL11.glVertex2d(x + width, y);
		GL11.glTexCoord2f(0.0F, 1.0F);
		GL11.glVertex2d(x, y);
		GL11.glEnd();
	}

	private static int cachedDisplayW = -1, cachedDisplayH = -1, cachedGuiScale = -1;
	private static boolean cachedUnicode;
	private static double cachedQuadW, cachedQuadH;

	public static void drawQuad() {
		final int w = mc.displayWidth;
		final int h = mc.displayHeight;
		final int guiScale = mc.gameSettings.guiScale;
		final boolean unicode = mc.isUnicode();

		if (w != cachedDisplayW || h != cachedDisplayH || guiScale != cachedGuiScale || unicode != cachedUnicode) {
			final ScaledResolution scaledResolution = new ScaledResolution(mc);
			cachedQuadW = scaledResolution.getScaledWidthD();
			cachedQuadH = scaledResolution.getScaledHeightD();
			cachedDisplayW = w;
			cachedDisplayH = h;
			cachedGuiScale = guiScale;
			cachedUnicode = unicode;
		}

		drawQuad(0.0, 0.0, cachedQuadW, cachedQuadH);
	}

	private String convertFileToString(ResourceLocation file) {
		final IResourceManager resourceManager = mc.getResourceManager();

		try (BufferedReader bufferedReader = new BufferedReader(
			new InputStreamReader(resourceManager.getResource(file).getInputStream()))) {
			final StringBuilder src = new StringBuilder();
			for (String s; (s = bufferedReader.readLine()) != null; ) {
				src.append(s).append(System.lineSeparator());
			}
			return src.toString();
		} catch (Exception e) {
			System.err.println("[Shader] Can't read " + file + ": " + e);
		}
		return null;
	}

	private int createShader(String source, int shaderType, ResourceLocation name) {
		if (source == null) {
			throw new IllegalStateException("Shader source is missing: " + name);
		}

		int shader = GL20.glCreateShader(shaderType);
		GL20.glShaderSource(shader, source);
		GL20.glCompileShader(shader);

		if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
			System.err.println("[Shader] Compile error (" + name + "):\n"
				+ GL20.glGetShaderInfoLog(shader, 4096));
		}
		return shader;
	}

	public void renderShader(double x,double y , double width, double height) {
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2f(0, 1);
		GL11.glVertex2d(x, y);
		GL11.glTexCoord2f(0, 0);
		GL11.glVertex2d(x, y+height);
		GL11.glTexCoord2f(1, 0);
		GL11.glVertex2d(x+width, y+height);
		GL11.glTexCoord2f(1, 1);
		GL11.glVertex2d(x+width, y);
		GL11.glEnd();
	}

	public void start() {
		GL20.glUseProgram(programId);
	}

	public static void stop() {
		GL20.glUseProgram(0);
	}

	public void uniform(final String name, final Color color) {
		GL20.glUniform4f(getLocation(name), color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F, color.getAlpha() / 255.0F);
	}

	public void uniform(final String name, final FloatBuffer floatBuffer) {
		GL20.glUniform1(getLocation(name), floatBuffer);
	}

	public void uniform(final String name, final int i) {
		GL20.glUniform1i(getLocation(name), i);
	}

	public void uniform(final String name, final int i, final int j) {
		GL20.glUniform2i(getLocation(name), i, j);
	}

	public void uniform(final String name, final float f) {
		GL20.glUniform1f(getLocation(name), f);
	}

	public void uniform(final String name, final float f, final float g) {
		GL20.glUniform2f(getLocation(name), f, g);
	}

	public void uniform(final String name, final float f, final float g, final float h) {
		GL20.glUniform3f(getLocation(name), f, g, h);
	}

	public void uniform(final String name, final float f, final float g, final float h, final float i) {
		GL20.glUniform4f(getLocation(name), f, g, h, i);
	}

	public int getLocation(final String name) {
		return locations.computeIfAbsent(name, n -> GL20.glGetUniformLocation(programId, n));
	}
}