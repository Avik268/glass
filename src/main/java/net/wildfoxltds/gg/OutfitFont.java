package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The Outfit font, drawn from the pre-rendered bitmap sheets in assets/glassclient/textures/font.
 * Each sheet is a 16 x 6 grid holding ASCII 32..127. Every size is its own sheet, so text is drawn 1:1 with
 * screen pixels and stays sharp at any GUI scale. All public coordinates are in GUI units.
 */
public final class OutfitFont {
	private static final int[] SIZES = { 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 38, 40, 44, 48, 50, 52, 56, 60, 64, 72, 80, 88, 96 };

	private static final class Face {
		ResourceLocation tex;
		int w, h, cw, ch, capTop, baseline;
		int[] adv = new int[96];
		int space;
	}

	private static final Map<Integer, Face> FACES = new HashMap<Integer, Face>();
	private static final Face MISSING = new Face();
	private static Boolean available;

	private OutfitFont() {}

	// ------------------------------------------------------------ faces

	private static int snap(int em) {
		int best = SIZES[0];
		for (int s : SIZES) if (Math.abs(s - em) < Math.abs(best - em)) best = s;
		return best;
	}

	private static Face face(boolean bold, int size) {
		int key = (bold ? 1000 : 0) + size;
		Face f = FACES.get(key);
		if (f != null) return f == MISSING ? null : f;
		f = load(bold, size);
		FACES.put(key, f == null ? MISSING : f);
		return f;
	}

	private static Face load(boolean bold, int size) {
		try {
			ResourceLocation loc = new ResourceLocation("glassclient", "textures/font/" + (bold ? "b" : "r") + size + ".png");
			InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(loc).getInputStream();
			BufferedImage img = ImageIO.read(in);
			in.close();
			Face f = new Face();
			f.tex = loc;
			f.w = img.getWidth();
			f.h = img.getHeight();
			f.cw = f.w / 16;
			f.ch = f.h / 6;
			for (int g = 0; g < 96; g++) {
				int col = g % 16, row = g / 16, right = 0;
				for (int x = 0; x < f.cw; x++)
					for (int y = 0; y < f.ch; y++)
						if (((img.getRGB(col * f.cw + x, row * f.ch + y) >>> 24) & 255) > 8) { right = x + 1; break; }
				f.adv[g] = right == 0 ? 0 : right + 1;
			}
			f.space = Math.max(2, Math.round(size * 0.21f));
			// vertical metrics from the letter "H": top and bottom of its pixels
			int hIdx = 'H' - 32, hc = hIdx % 16, hr = hIdx / 16, top = f.ch, bottom = 0;
			for (int y = 0; y < f.ch; y++)
				for (int x = 0; x < f.cw; x++)
					if (((img.getRGB(hc * f.cw + x, hr * f.ch + y) >>> 24) & 255) > 8) { top = Math.min(top, y); bottom = Math.max(bottom, y + 1); break; }
			f.capTop = top == f.ch ? Math.round(size * 0.2f) : top;
			f.baseline = bottom == 0 ? Math.round(size * 0.9f) : bottom;
			return f;
		} catch (Throwable t) {
			return null;
		}
	}

	public static boolean available() {
		if (available == null) available = face(false, 20) != null && face(true, 20) != null;
		return available;
	}

	private static int scaleFactor() {
		Minecraft mc = Minecraft.getMinecraft();
		return new ScaledResolution(mc).getScaleFactor();
	}

	/** Nominal font size in pixels that gives menu text a cap height of about 7 GUI units. */
	private static int menuEm() { return snap(Math.round(10f * scaleFactor())); }

	// ------------------------------------------------------------ measuring

	private static int pixelWidth(Face f, String s) {
		int w = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == ' ') { w += f.space; continue; }
			int g = c - 32;
			if (g < 0 || g >= 96) g = '?' - 32;
			w += f.adv[g];
		}
		return Math.max(0, w - 1);
	}

	/** Width in GUI units at menu size. */
	public static float width(String s, boolean bold) {
		Face f = face(bold, menuEm());
		if (f == null) return Gfx.font().getStringWidth(s);
		return pixelWidth(f, s) / (float) scaleFactor();
	}

	/** Width in GUI units at an explicit pixel size. */
	public static float widthPx(String s, boolean bold, int emPx) {
		Face f = face(bold, snap(emPx));
		if (f == null) return Gfx.font().getStringWidth(s);
		return pixelWidth(f, s) / (float) scaleFactor();
	}

	// ------------------------------------------------------------ drawing

	/** Draws menu-size text. y is the top of the capital letters. */
	public static void draw(String s, float x, float y, int color, boolean bold) {
		drawPx(s, x, y, color, bold, menuEm());
	}

	/** Draws text at an explicit pixel size (for large titles). */
	public static void drawPx(String s, float x, float y, int color, boolean bold, int emPx) {
		Face f = face(bold, snap(emPx));
		if (f == null) { Gfx.font().drawString(s, (int) x, (int) y, color); return; }
		int sf = scaleFactor();
		if ((color & 0xFC000000) == 0) color |= 0xFF000000;
		float a = ((color >>> 24) & 255) / 255f, r = ((color >> 16) & 255) / 255f, g = ((color >> 8) & 255) / 255f, b = (color & 255) / 255f;

		Minecraft.getMinecraft().getTextureManager().bindTexture(f.tex);
		GlStateManager.pushMatrix();
		GlStateManager.scale(1f / sf, 1f / sf, 1f);
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(r, g, b, a);

		float px = Math.round(x * sf), py = Math.round(y * sf) - f.capTop;
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == ' ') { px += f.space; continue; }
			int idx = c - 32;
			if (idx < 0 || idx >= 96) idx = '?' - 32;
			int adv = f.adv[idx];
			if (adv > 0) {
				double u0 = (idx % 16) * f.cw / (double) f.w, v0 = (idx / 16) * f.ch / (double) f.h;
				double u1 = u0 + f.cw / (double) f.w, v1 = v0 + f.ch / (double) f.h;
				wr.pos(px, py + f.ch, 0).tex(u0, v1).endVertex();
				wr.pos(px + f.cw, py + f.ch, 0).tex(u1, v1).endVertex();
				wr.pos(px + f.cw, py, 0).tex(u1, v0).endVertex();
				wr.pos(px, py, 0).tex(u0, v0).endVertex();
			}
			px += adv;
		}
		t.draw();
		GlStateManager.disableBlend();
		GlStateManager.popMatrix();
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	// ------------------------------------------------------------ icons and logo

	private static Boolean iconsOk;

	public static boolean iconsAvailable() {
		if (iconsOk == null) {
			try {
				Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("glassclient", "textures/font/i64.png")).getInputStream().close();
				iconsOk = true;
			} catch (Throwable t) { iconsOk = false; }
		}
		return iconsOk;
	}

	private static int snapTo(int[] sizes, int px) {
		int best = sizes[0];
		for (int s : sizes) if (Math.abs(s - px) < Math.abs(best - px)) best = s;
		return best;
	}

	private static void quad(ResourceLocation tex, float x, float y, float size, int color, double u0, double v0, double u1, double v1, int px) {
		int sf = scaleFactor();
		if ((color & 0xFC000000) == 0) color |= 0xFF000000;
		Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
		GlStateManager.pushMatrix();
		GlStateManager.scale(1f / sf, 1f / sf, 1f);
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, ((color >>> 24) & 255) / 255f);
		// centre the pixel-exact glyph inside the requested box
		float px0 = Math.round(x * sf + (size * sf - px) / 2f), py0 = Math.round(y * sf + (size * sf - px) / 2f);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		wr.pos(px0, py0 + px, 0).tex(u0, v1).endVertex();
		wr.pos(px0 + px, py0 + px, 0).tex(u1, v1).endVertex();
		wr.pos(px0 + px, py0, 0).tex(u1, v0).endVertex();
		wr.pos(px0, py0, 0).tex(u0, v0).endVertex();
		t.draw();
		GlStateManager.disableBlend();
		GlStateManager.popMatrix();
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	/** Draws icon number idx inside a square of "size" GUI units. White glyphs, tinted with color. */
	public static void icon(int idx, float x, float y, float size, int color) {
		if (!iconsAvailable()) return;
		int px = snapTo(Icons.ICON_SIZES, Math.round(size * scaleFactor()));
		int col = idx % 9, row = idx / 9;
		ResourceLocation tex = new ResourceLocation("glassclient", "textures/font/i" + px + ".png");
		quad(tex, x, y, size, color, col / 9.0, row / 6.0, (col + 1) / 9.0, (row + 1) / 6.0, px);
	}

	/** Draws the Glass logo inside a square of "size" GUI units. */
	public static void logo(float x, float y, float size, int color) {
		if (!iconsAvailable()) return;
		int px = snapTo(Icons.LOGO_SIZES, Math.round(size * scaleFactor()));
		ResourceLocation tex = new ResourceLocation("glassclient", "textures/font/l" + px + ".png");
		quad(tex, x, y, size, color, 0, 0, 1, 1, px);
	}
}
