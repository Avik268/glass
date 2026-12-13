package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 3D Skins. Every visible pixel of the outer skin layers (hat, jacket, sleeves, pants) becomes a small
 * cube that sticks out of the body, so transparent pixels leave real gaps. The cubes are built once per
 * skin and stored in OpenGL display lists.
 */
public final class SkinVoxels implements LayerRenderer<AbstractClientPlayer> {
	private static final int HAT = 0;
	private static final int[][] UV = { { 32, 0 }, { 16, 32 }, { 48, 48 }, { 40, 32 }, { 0, 48 }, { 0, 32 } };

	private static final Map<String, int[]> LISTS = new LinkedHashMap<String, int[]>(16, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<String, int[]> e) {
			if (size() <= 40) return false;
			for (int id : e.getValue()) if (id != 0) GLAllocation.deleteDisplayLists(id);
			return true;
		}
	};
	private static final Map<String, Long> FAILED = new HashMap<String, Long>();
	private static Field imageField;

	// state shared between the Pre hook and the layer (one player at a time)
	private static boolean ready;
	private static int[] lists;
	private static final boolean[] wasVisible = new boolean[6];
	private static ModelPlayer model;

	private final RenderPlayer owner;

	private SkinVoxels(RenderPlayer owner) { this.owner = owner; }

	// ------------------------------------------------------------ install / hooks

	/** Adds the layer to the default and slim player renderers. */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static void install() {
		try {
			Method add = ReflectionHelper.findMethod(net.minecraft.client.renderer.entity.RendererLivingEntity.class, null,
				new String[] { "addLayer", "func_177094_a" }, LayerRenderer.class);
			for (Object o : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
				RenderPlayer rp = (RenderPlayer) o;
				add.invoke(rp, new SkinVoxels(rp));
			}
		} catch (Throwable t) {
			GlassClient.LOGGER.warn("3D skins unavailable", t);
		}
	}

	/** Called right before a player model is drawn (after vanilla set which skin layers are visible). */
	public static void prepare(Minecraft mc, Object entity, Object renderer) {
		ready = false;
		if (!ModuleManager.SKIN_3D.enabled || !(entity instanceof AbstractClientPlayer) || !(renderer instanceof RenderPlayer)) return;
		AbstractClientPlayer p = (AbstractClientPlayer) entity;
		if (p.isInvisible() || p.isSpectator()) return;

		boolean slim = "slim".equals(p.getSkinType());
		float t = (float) ModuleManager.SKIN_3D.get("depth").asNum();
		int[] l = listsFor(mc, p.getLocationSkin(), slim, t);
		if (l == null) return;

		ModelPlayer m = ((RenderPlayer) renderer).getMainModel();
		boolean hat = ModuleManager.SKIN_3D.get("hat").asBool();
		wasVisible[0] = m.bipedHeadwear.showModel && hat;
		wasVisible[1] = m.bipedBodyWear.showModel;
		wasVisible[2] = m.bipedLeftArmwear.showModel;
		wasVisible[3] = m.bipedRightArmwear.showModel;
		wasVisible[4] = m.bipedLeftLegwear.showModel;
		wasVisible[5] = m.bipedRightLegwear.showModel;

		// hide the flat layers, the layer below draws the cubes instead
		if (wasVisible[0]) m.bipedHeadwear.showModel = false;
		m.bipedBodyWear.showModel = false;
		m.bipedLeftArmwear.showModel = false;
		m.bipedRightArmwear.showModel = false;
		m.bipedLeftLegwear.showModel = false;
		m.bipedRightLegwear.showModel = false;

		model = m;
		lists = l;
		ready = true;
	}

	public static void finish() { ready = false; }

	// ------------------------------------------------------------ the layer

	@Override
	public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks,
							  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
		if (!ready || model == null || p.isInvisible()) return;
		ModelPlayer m = model;
		// the base parts are used for the transform: they are always visible and have the same pose as the layers
		net.minecraft.client.model.ModelRenderer[] base = { m.bipedHead, m.bipedBody, m.bipedLeftArm, m.bipedRightArm, m.bipedLeftLeg, m.bipedRightLeg };

		Minecraft.getMinecraft().getTextureManager().bindTexture(p.getLocationSkin());
		GlStateManager.enableRescaleNormal();
		for (int i = 0; i < 6; i++) {
			if (!wasVisible[i] || lists[i] == 0) continue;
			GlStateManager.pushMatrix();
			base[i].postRender(scale);
			GlStateManager.scale(scale, scale, scale);
			GL11.glCallList(lists[i]);
			GlStateManager.popMatrix();
		}
		GlStateManager.disableRescaleNormal();
		ready = false;
	}

	@Override
	public boolean shouldCombineTextures() { return false; }

	// ------------------------------------------------------------ loading the skin

	private static int[] listsFor(Minecraft mc, ResourceLocation loc, boolean slim, float t) {
		String key = loc + (slim ? "|s|" : "|c|") + Math.round(t * 100);
		int[] l = LISTS.get(key);
		if (l != null) return l;
		Long failed = FAILED.get(key);
		long now = System.currentTimeMillis();
		if (failed != null && now - failed < 5000) return null;

		BufferedImage img = imageOf(mc, loc);
		if (img == null || img.getWidth() < 64 || img.getWidth() % 64 != 0 || img.getHeight() != img.getWidth()) {
			FAILED.put(key, now); // old 64x32 skins keep the flat layers
			return null;
		}
		l = new int[6];
		for (int i = 0; i < 6; i++) {
			int w = 4, h = 12, d = 4;
			float ox = -2, oy = 0, oz = -2;
			switch (i) {
				case 0: w = 8; h = 8; d = 8; ox = -4; oy = -8; oz = -4; break;      // hat
				case 1: w = 8; ox = -4; break;                                      // jacket
				case 2: w = slim ? 3 : 4; ox = -1; oy = -2; break;                  // left sleeve
				case 3: w = slim ? 3 : 4; ox = slim ? -2 : -3; oy = -2; break;      // right sleeve
				default: break;                                                     // pants
			}
			l[i] = compile(build(img, UV[i][0], UV[i][1], ox, oy, oz, w, h, d, t));
		}
		LISTS.put(key, l);
		return l;
	}

	private static BufferedImage imageOf(Minecraft mc, ResourceLocation loc) {
		try {
			ITextureObject tex = mc.getTextureManager().getTexture(loc);
			if (tex instanceof ThreadDownloadImageData) {
				if (imageField == null)
					imageField = ReflectionHelper.findField(ThreadDownloadImageData.class, "bufferedImage", "field_110560_d");
				BufferedImage b = (BufferedImage) imageField.get(tex);
				if (b != null) return b;
			}
		} catch (Throwable ignored) {}
		try {
			IResource r = mc.getResourceManager().getResource(loc); // built-in skins (Steve, Alex)
			return ImageIO.read(r.getInputStream());
		} catch (Throwable ignored) {
			return null;
		}
	}

	// ------------------------------------------------------------ building the cubes (model units, Y points down)

	private static final class Buf {
		float[] a = new float[8192];
		int n;
		void add(float v) { if (n == a.length) a = Arrays.copyOf(a, n * 2); a[n++] = v; }
		float[] done() { return Arrays.copyOf(a, n); }
	}

	private static final int[][] EI = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { 1, 0, 0 }, { 1, 0, 0 } };
	private static final int[][] EJ = { { 0, 1, 0 }, { 0, 1, 0 }, { 0, 1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 } };
	private static final int[][] EN = { { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 }, { 1, 0, 0 }, { 0, -1, 0 }, { 0, 1, 0 } };

	private static float[] build(BufferedImage img, int U, int V, float ox, float oy, float oz, int w, int h, int d, float t) {
		float sc = img.getWidth() / 64f;
		Buf out = new Buf();
		for (int f = 0; f < 6; f++) {
			int u0, v0, cw, ch;
			float[] o;
			switch (f) {
				case 0: u0 = U + d; v0 = V + d; cw = w; ch = h; o = new float[] { ox, oy, oz }; break;
				case 1: u0 = U + 2 * d + w; v0 = V + d; cw = w; ch = h; o = new float[] { ox + w, oy, oz + d }; break;
				case 2: u0 = U; v0 = V + d; cw = d; ch = h; o = new float[] { ox, oy, oz + d }; break;
				case 3: u0 = U + d + w; v0 = V + d; cw = d; ch = h; o = new float[] { ox + w, oy, oz }; break;
				case 4: u0 = U + d; v0 = V; cw = w; ch = d; o = new float[] { ox, oy, oz + d }; break;
				default: u0 = U + d + w; v0 = V; cw = w; ch = d; o = new float[] { ox, oy + h, oz }; break;
			}
			int[] ei = EI[f], ej = EJ[f], en = EN[f];

			boolean[][] solid = new boolean[cw][ch];
			for (int i = 0; i < cw; i++)
				for (int j = 0; j < ch; j++)
					solid[i][j] = opaque(img, sc, u0 + i, v0 + j);

			for (int i = 0; i < cw; i++) {
				for (int j = 0; j < ch; j++) {
					if (!solid[i][j]) continue;
					float[] lo = new float[3], hi = new float[3];
					for (int k = 0; k < 3; k++) {
						float c0 = o[k] + i * ei[k] + j * ej[k];
						float c1 = o[k] + (i + 1) * ei[k] + (j + 1) * ej[k];
						float c2 = c0 + t * en[k];
						lo[k] = Math.min(Math.min(c0, c1), c2);
						hi[k] = Math.max(Math.max(c0, c1), c2);
					}
					float pu = (u0 + i + 0.5f) / 64f, pv = (v0 + j + 0.5f) / 64f;
					quad(out, lo, hi, en, pu, pv);
					if (i == 0 || !solid[i - 1][j]) quad(out, lo, hi, neg(ei), pu, pv);
					if (i == cw - 1 || !solid[i + 1][j]) quad(out, lo, hi, ei, pu, pv);
					if (j == 0 || !solid[i][j - 1]) quad(out, lo, hi, neg(ej), pu, pv);
					if (j == ch - 1 || !solid[i][j + 1]) quad(out, lo, hi, ej, pu, pv);
				}
			}
		}
		return out.done();
	}

	private static int[] neg(int[] v) { return new int[] { -v[0], -v[1], -v[2] }; }

	private static boolean opaque(BufferedImage img, float sc, int px, int py) {
		int x = Math.min(img.getWidth() - 1, (int) ((px + 0.5f) * sc)), y = Math.min(img.getHeight() - 1, (int) ((py + 0.5f) * sc));
		return ((img.getRGB(x, y) >>> 24) & 0xFF) > 0;
	}

	private static void quad(Buf out, float[] lo, float[] hi, int[] n, float u, float v) {
		int ax = n[0] != 0 ? 0 : n[1] != 0 ? 1 : 2;
		int sg = n[ax];
		int a1 = (ax + 1) % 3, a2 = (ax + 2) % 3;
		float c = sg > 0 ? hi[ax] : lo[ax];
		float[][] cn = { { lo[a1], lo[a2] }, { hi[a1], lo[a2] }, { hi[a1], hi[a2] }, { lo[a1], hi[a2] } };
		for (int k = 0; k < 4; k++) {
			float[] q = cn[sg > 0 ? k : 3 - k];
			float[] p = new float[3];
			p[ax] = c; p[a1] = q[0]; p[a2] = q[1];
			out.add(p[0]); out.add(p[1]); out.add(p[2]);
			out.add(u); out.add(v);
			out.add(n[0]); out.add(n[1]); out.add(n[2]);
		}
	}

	/** Stores the cubes in a display list. Returns 0 when the part has no visible pixels. */
	private static int compile(float[] q) {
		if (q.length == 0) return 0;
		int id = GLAllocation.generateDisplayLists(1);
		GL11.glNewList(id, GL11.GL_COMPILE);
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX_NORMAL);
		for (int i = 0; i < q.length; i += 8)
			wr.pos(q[i], q[i + 1], q[i + 2]).tex(q[i + 3], q[i + 4]).normal(q[i + 5], q[i + 6], q[i + 7]).endVertex();
		tess.draw();
		GL11.glEndList();
		return id;
	}
}
