package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Small 2D drawing helpers (rounded rectangles, gradients, text, clipping) for Minecraft 1.8.9. */
public final class Gfx {
	private Gfx() {}

	public static FontRenderer font() { return Minecraft.getMinecraft().fontRendererObj; }

	// ---------- colours ----------

	public static int alpha(int color, float mul) {
		int a = Math.max(0, Math.min(255, Math.round(((color >>> 24) & 255) * mul)));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static int lerp(int c1, int c2, float t) {
		int a = (int) (((c1 >>> 24) & 255) + ((((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t));
		int r = (int) (((c1 >> 16) & 255) + ((((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t));
		int g = (int) (((c1 >> 8) & 255) + ((((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t));
		int b = (int) ((c1 & 255) + (((c2 & 255) - (c1 & 255)) * t));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	// ---------- shapes ----------

	private static int inset(int i, int h, int r) {
		double dy;
		if (i < r) dy = r - i - 0.5;
		else if (i >= h - r) dy = i - (h - r) + 0.5;
		else return 0;
		return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
	}

	public static void round(int x, int y, int w, int h, int r, int color) { roundGradient(x, y, w, h, r, color, color); }

	public static void roundGradient(int x, int y, int w, int h, int r, int top, int bottom) {
		if (w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i < h; i++) {
			int in = inset(i, h, r);
			int c = (top == bottom) ? top : lerp(top, bottom, (i + 0.5f) / h);
			int a = (c >>> 24) & 255, rr = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
			double x0 = x + in, x1 = x + w - in, y0 = y + i, y1 = y + i + 1;
			wr.pos(x0, y1, 0).color(rr, g, b, a).endVertex();
			wr.pos(x1, y1, 0).color(rr, g, b, a).endVertex();
			wr.pos(x1, y0, 0).color(rr, g, b, a).endVertex();
			wr.pos(x0, y0, 0).color(rr, g, b, a).endVertex();
		}
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
	}

	/** One pixel ring just inside the given rectangle. */
	public static void outline(int x, int y, int w, int h, int r, int color) {
		if (w <= 2 || h <= 2) return;
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		int a = (color >>> 24) & 255, rr = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
		for (int i = 0; i < h; i++) {
			int in = inset(i, h, r);
			double y0 = y + i, y1 = y + i + 1;
			if (i == 0 || i == h - 1) {
				quad(wr, x + in, x + w - in, y0, y1, rr, g, b, a);
			} else {
				int nextIn = Math.min(inset(i - 1, h, r), inset(i + 1, h, r));
				int width = Math.max(1, in - nextIn + 1);
				quad(wr, x + in, x + in + width, y0, y1, rr, g, b, a);
				quad(wr, x + w - in - width, x + w - in, y0, y1, rr, g, b, a);
			}
		}
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
	}

	private static void quad(WorldRenderer wr, double x0, double x1, double y0, double y1, int r, int g, int b, int a) {
		wr.pos(x0, y1, 0).color(r, g, b, a).endVertex();
		wr.pos(x1, y1, 0).color(r, g, b, a).endVertex();
		wr.pos(x1, y0, 0).color(r, g, b, a).endVertex();
		wr.pos(x0, y0, 0).color(r, g, b, a).endVertex();
	}

	public static void box(int x, int y, int w, int h, int color) {
		net.minecraft.client.gui.Gui.drawRect(x, y, x + w, y + h, color);
	}

	/** Filled rounded rectangle with a thin border. */
	public static void panel(int x, int y, int w, int h, int r, int fillTop, int fillBottom, int border) {
		roundGradient(x, y, w, h, r, fillTop, fillBottom);
		if ((border >>> 24) != 0) outline(x, y, w, h, r, border);
	}

	// ---------- text ----------

	/** When true (set by the Glass screens while they draw) text uses the Outfit font instead of Minecraft's. */
	public static boolean outfit;

	private static boolean useOutfit() {
		return outfit && ModuleManager.PREFERENCES.get("font").asBool() && OutfitFont.available();
	}

	public static int width(String s) {
		return useOutfit() ? (int) Math.ceil(OutfitFont.width(s, false)) : font().getStringWidth(s);
	}

	public static void text(String s, int x, int y, int color) {
		if (useOutfit()) OutfitFont.draw(s, x, y + 1, color, false);
		else font().drawString(s, x, y, color);
	}

	public static void bold(String s, int x, int y, int color) {
		if (useOutfit()) OutfitFont.draw(s, x, y + 1, color, true);
		else font().drawString("\u00a7l" + s, x, y, color);
	}

	public static void shadow(String s, int x, int y, int color) { font().drawStringWithShadow(s, x, y, color); }

	public static void center(String s, int cx, int y, int color) { text(s, cx - width(s) / 2, y, color); }

	public static void right(String s, int rx, int y, int color) { text(s, rx - width(s), y, color); }

	public static String trim(String s, int maxW) {
		if (width(s) <= maxW) return s;
		String out = s;
		while (out.length() > 0 && width(out + "...") > maxW) out = out.substring(0, out.length() - 1);
		return out + "...";
	}

	// ---------- icons ----------

	public static void icon(int idx, float x, float y, float size, int color) { OutfitFont.icon(idx, x, y, size, color); }

	public static void logo(float x, float y, float size, int color) { OutfitFont.logo(x, y, size, color); }

	// ---------- scissor ----------

	public static void clip(int x, int y, int w, int h) {
		Minecraft mc = Minecraft.getMinecraft();
		int f = new ScaledResolution(mc).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(x * f, mc.displayHeight - (y + h) * f, Math.max(0, w * f), Math.max(0, h * f));
	}

	public static void unclip() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

	public static void reset() { GlStateManager.color(1f, 1f, 1f, 1f); }
}
