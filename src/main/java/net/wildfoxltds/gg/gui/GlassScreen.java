package net.wildfoxltds.gg.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;
import net.minecraft.util.ChatAllowedCharacters;
import net.wildfoxltds.gg.Gfx;
import net.wildfoxltds.gg.Icons;
import net.wildfoxltds.gg.GlassConfig;
import net.wildfoxltds.gg.Keybinds;
import net.wildfoxltds.gg.Module;
import net.wildfoxltds.gg.ModuleManager;
import net.wildfoxltds.gg.Profiles;
import net.wildfoxltds.gg.Setting;
import net.wildfoxltds.gg.Theme;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The Glass menu: mods, profiles, themes, preferences. */
public class GlassScreen extends GuiScreen {
	private static final int MODS = 0, VIDEO = 1, PROFILES = 2, THEMES = 3, PREFS = 4, ABOUT = 5, SETTINGS = 6;
	private static final String[] NAV = { "Mods", "Video", "Profiles", "Themes", "Settings", "About" };
	private static final int[] NAV_ICON = { Icons.SLIDERS, Icons.MONITOR, Icons.USER, Icons.PALETTE, Icons.GEAR, Icons.CHAT };
	private static final int[] TAB_ICON = { -1, Icons.STAR5, Icons.EYE, Icons.GAUGE, Icons.LAYOUT };
	private static final String[] TABS = { "All", "Features", "Rendering", "Performance", "HUD" };

	private static final int TXT = 0xFFFFFFFF, TXT2 = 0xFFB4B4C8, TXT3 = 0xFF80809A;

	private static final class Hit {
		final int x, y, w, h; final Runnable action;
		Hit(int x, int y, int w, int h, Runnable action) { this.x = x; this.y = y; this.w = w; this.h = h; this.action = action; }
		boolean in(int mx, int my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
	}

	/** Anything that can be dragged as a slider: a mod setting or a video option. */
	private interface Slider {
		String name();
		double min();
		double max();
		double get();
		void set(double v);
		boolean integer();
		String label();
	}

	private static final class SettingSlider implements Slider {
		final Setting s;
		SettingSlider(Setting s) { this.s = s; }
		public String name() { return s.name; }
		public double min() { return s.min; }
		public double max() { return s.max; }
		public double get() { return s.asNum(); }
		public void set(double v) { s.set(v); }
		public boolean integer() { return (s.max - s.min) >= 20; }
		public String label() { return integer() ? String.valueOf(Math.round(s.asNum())) : String.format(Locale.ROOT, "%.2f", s.asNum()); }
	}

	/** One row of the Video page. */
	private abstract static class VRow { final String name; VRow(String name) { this.name = name; } }

	private static final class VToggle extends VRow {
		final java.util.concurrent.Callable<Boolean> get; final Runnable flip;
		VToggle(String n, java.util.concurrent.Callable<Boolean> get, Runnable flip) { super(n); this.get = get; this.flip = flip; }
		boolean on() { try { return get.call(); } catch (Exception e) { return false; } }
	}

	private static final class VCycle extends VRow {
		final String[] labels; final java.util.concurrent.Callable<Integer> get; final Runnable next;
		VCycle(String n, String[] labels, java.util.concurrent.Callable<Integer> get, Runnable next) { super(n); this.labels = labels; this.get = get; this.next = next; }
		String label() { try { int i = get.call(); return labels[Math.max(0, Math.min(labels.length - 1, i))]; } catch (Exception e) { return "?"; } }
	}

	private static final class VSlider extends VRow implements Slider {
		final double min, max; final java.util.concurrent.Callable<Double> get; 
		final DoubleSink sink; final Fmt fmt;
		VSlider(String n, double min, double max, java.util.concurrent.Callable<Double> get, DoubleSink sink, Fmt fmt) {
			super(n); this.min = min; this.max = max; this.get = get; this.sink = sink; this.fmt = fmt;
		}
		public String name() { return name; }
		public double min() { return min; }
		public double max() { return max; }
		public double get() { try { return get.call(); } catch (Exception e) { return min; } }
		public void set(double v) { sink.set(v); }
		public boolean integer() { return true; }
		public String label() { return fmt.f(get()); }
	}

	private interface DoubleSink { void set(double v); }
	private interface Fmt { String f(double v); }

	private final GuiScreen parent;
	private java.util.List<Object> videoRows;
	private final List<Hit> hits = new ArrayList<Hit>();
	private final Map<String, Float> anim = new HashMap<String, Float>();

	private int page = MODS, tab = 0, scroll, maxScroll;
	private String query = "";
	private Module selected;
	private Slider dragging;
	private int dragX, dragW;
	private long openedAt = System.currentTimeMillis(), lastNs = System.nanoTime();
	private float dt;

	// geometry of the current frame
	private int wx, wy, ww, wh, cx, cy, cw, ch;

	public GlassScreen(GuiScreen parent) { this.parent = parent; }

	@Override
	public boolean doesGuiPauseGame() { return false; }

	@Override
	public void onGuiClosed() { GlassConfig.save(); mc.gameSettings.saveOptions(); }

	private void close() { mc.displayGuiScreen(parent); }

	// ------------------------------------------------------------ drawing

	private float ease(String key, float target) {
		Float cur = anim.get(key);
		float v = cur == null ? target : cur + (target - cur) * Math.min(1f, dt * 14f);
		anim.put(key, v);
		return v;
	}

	@Override
	public void drawScreen(int mx, int my, float pt) {
		Gfx.outfit = true;
		try {
			drawAll(mx, my);
		} finally {
			Gfx.outfit = false;
		}
		Gfx.reset();
	}

	private void drawAll(int mx, int my) {
		long now = System.nanoTime();
		dt = Math.min((now - lastNs) / 1e9f, 0.1f);
		lastNs = now;
		hits.clear();

		float open = ModuleManager.PREFERENCES.get("anim").asBool()
			? Math.min(1f, (System.currentTimeMillis() - openedAt) / 180f) : 1f;
		float fade = open * (2f - open); // ease out

		drawRect(0, 0, width, height, Gfx.alpha((int) (ModuleManager.PREFERENCES.get("dim").asNum() * 255) << 24, fade));

		ww = Math.min(width - 16, 400);
		wh = Math.min(height - 16, 240);
		wx = (width - ww) / 2;
		wy = (height - wh) / 2 + Math.round((1f - fade) * 8);
		float op = (float) ModuleManager.PREFERENCES.get("opacity").asNum() * fade;

		// window
		Gfx.round(wx - 2, wy - 2, ww + 4, wh + 4, 9, Gfx.alpha(0x40000000, fade));
		Gfx.panel(wx, wy, ww, wh, 8, Gfx.alpha(0xFF1B1B2A, op + 0.25f), Gfx.alpha(0xFF0F0F18, op + 0.25f), Gfx.alpha(0x30FFFFFF, fade));

		drawSidebar(mx, my, fade);

		cx = wx + 96;
		cy = wy + 10;
		cw = ww - 106;
		ch = wh - 20;
		if (page == MODS) drawMods(mx, my, fade);
		else if (page == VIDEO) drawVideo(mx, my);
		else if (page == PROFILES) drawProfiles(mx, my);
		else if (page == THEMES) drawThemes(mx, my);
		else if (page == PREFS) drawSettings(mx, my, ModuleManager.PREFERENCES, false);
		else if (page == ABOUT) drawAbout();
		else if (page == SETTINGS && selected != null) drawSettings(mx, my, selected, true);
	}

	private void drawSidebar(int mx, int my, float fade) {
		int sx = wx + 6, sy = wy + 6, sw = 82, sh = wh - 12;
		Gfx.panel(sx, sy, sw, sh, 6, Gfx.alpha(0x30FFFFFF, 0.6f), Gfx.alpha(0x10FFFFFF, 0.6f), 0x18FFFFFF);
		Gfx.logo(sx + 8, sy + 7, 16, Theme.LABEL);
		Gfx.bold("GLASS", sx + 28, sy + 8, TXT);
		Gfx.text("Client 1.8.9", sx + 28, sy + 20, TXT3);

		for (int i = 0; i < NAV.length; i++) {
			final int idx = i;
			int ny = sy + 40 + i * 20;
			boolean active = page == idx || (page == SETTINGS && idx == MODS);
			boolean hover = mx >= sx + 4 && mx < sx + sw - 4 && my >= ny && my < ny + 18;
			float a = ease("nav" + i, active ? 1f : hover ? 0.4f : 0f);
			if (a > 0.01f) Gfx.round(sx + 4, ny, sw - 8, 18, 5, Gfx.alpha(Theme.PURPLE, 0.55f * a));
			Gfx.icon(NAV_ICON[i], sx + 9, ny + 4, 10, active ? TXT : TXT2);
			Gfx.text(NAV[i], sx + 24, ny + 5, active ? TXT : TXT2);
			hits.add(new Hit(sx + 4, ny, sw - 8, 18, new Runnable() { public void run() { page = idx; scroll = 0; selected = null; } }));
		}

		// HUD editor button
		int by = sy + sh - 24;
		boolean hover = mx >= sx + 6 && mx < sx + sw - 6 && my >= by && my < by + 18;
		Gfx.round(sx + 6, by, sw - 12, 18, 5, hover ? Gfx.alpha(Theme.PURPLE, 0.85f) : Gfx.alpha(Theme.PURPLE, 0.55f));
		Gfx.icon(Icons.LAYOUT, sx + 12, by + 4, 10, TXT);
		Gfx.text("Edit HUD", sx + 27, by + 5, TXT);
		hits.add(new Hit(sx + 6, by, sw - 12, 18, new Runnable() { public void run() { mc.displayGuiScreen(new HudEditScreen(GlassScreen.this)); } }));
	}

	// ---------------- mods grid

	private List<Module> filtered() {
		List<Module> list = new ArrayList<Module>();
		String q = query.toLowerCase(Locale.ROOT);
		for (Module m : ModuleManager.ALL) {
			if (m.category == Module.HIDDEN) continue;
			if (tab != 0 && m.category != tab) continue;
			if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q) && !m.description.toLowerCase(Locale.ROOT).contains(q)) continue;
			list.add(m);
		}
		Collections.sort(list, new Comparator<Module>() {
			public int compare(Module a, Module b) { return a.name.compareToIgnoreCase(b.name); }
		});
		return list;
	}

	private void drawMods(int mx, int my, float fade) {
		// tabs
		int tx = cx;
		for (int i = 0; i < TABS.length; i++) {
			final int idx = i;
			boolean hasIcon = TAB_ICON[i] >= 0;
			int w = Gfx.width(TABS[i]) + 12 + (hasIcon ? 11 : 0);
			boolean on = tab == i;
			boolean hover = mx >= tx && mx < tx + w && my >= cy && my < cy + 16;
			Gfx.round(tx, cy, w, 16, 5, on ? Gfx.alpha(Theme.PURPLE, 0.7f) : hover ? 0x30FFFFFF : 0x18FFFFFF);
			if (hasIcon) Gfx.icon(TAB_ICON[i], tx + 5, cy + 4, 8, on ? TXT : TXT2);
			Gfx.text(TABS[i], tx + 6 + (hasIcon ? 11 : 0), cy + 4, on ? TXT : TXT2);
			hits.add(new Hit(tx, cy, w, 16, new Runnable() { public void run() { tab = idx; scroll = 0; } }));
			tx += w + 3;
		}
		// search
		int sw = Math.min(90, Math.max(50, cx + cw - tx - 4));
		int sx = cx + cw - sw;
		if (sx > tx) {
			Gfx.round(sx, cy, sw, 16, 5, 0x28000000);
			Gfx.outline(sx, cy, sw, 16, 5, 0x30FFFFFF);
			String shown = query.isEmpty() ? "Search..." : query + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
			Gfx.icon(Icons.SEARCH, sx + 4, cy + 4, 8, TXT2);
			Gfx.text(Gfx.trim(shown, sw - 30), sx + 15, cy + 4, query.isEmpty() ? TXT3 : TXT);
			if (!query.isEmpty()) {
				Gfx.icon(Icons.CLOSE, sx + sw - 12, cy + 5, 6, Theme.LABEL);
				hits.add(new Hit(sx + sw - 16, cy, 16, 16, new Runnable() { public void run() { query = ""; scroll = 0; } }));
			}
		}

		int gy = cy + 22, gh = ch - 22;
		int cols = cw >= 290 ? 3 : 2, gap = 5;
		int cardW = (cw - gap * (cols - 1)) / cols, cardH = 38;
		List<Module> list = filtered();
		int rows = (list.size() + cols - 1) / cols;
		maxScroll = Math.max(0, rows * (cardH + gap) - gap - gh);
		scroll = Math.max(0, Math.min(maxScroll, scroll));

		Gfx.clip(cx, gy, cw, gh);
		for (int i = 0; i < list.size(); i++) {
			final Module m = list.get(i);
			int x = cx + (i % cols) * (cardW + gap);
			int y = gy + (i / cols) * (cardH + gap) - scroll;
			if (y + cardH < gy || y > gy + gh) continue;
			boolean hover = mx >= x && mx < x + cardW && my >= Math.max(y, gy) && my < Math.min(y + cardH, gy + gh);
			float on = ease("m" + m.id, m.enabled ? 1f : 0f);

			Gfx.panel(x, y, cardW, cardH, 6, hover ? 0x38FFFFFF : 0x24FFFFFF, 0x10FFFFFF,
				Gfx.lerp(0x20FFFFFF, Gfx.alpha(Theme.PURPLE, 0.8f), on));
			Gfx.icon(Icons.forModule(m.id), x + 7, y + 6, 9, Gfx.lerp(TXT2, Theme.LABEL, on));
			Gfx.text(Gfx.trim(m.name, cardW - 40), x + 20, y + 6, TXT);
			Gfx.text(Gfx.trim(m.description, cardW - 27), x + 20, y + 18, TXT3);

			// toggle pill
			int px = x + cardW - 26, py = y + cardH - 12;
			Gfx.round(px, py - 1, 20, 9, 4, Gfx.lerp(0x50FFFFFF, Theme.PURPLE, on));
			int kx = px + 1 + Math.round(on * 10);
			Gfx.round(kx, py, 8, 7, 3, 0xFFFFFFFF);

			// settings glyph
			if (!m.settings.isEmpty()) {
				boolean gh2 = mx >= x + cardW - 18 && mx < x + cardW - 2 && my >= y + 2 && my < y + 14 && my >= gy && my < gy + gh;
				for (int d = 0; d < 3; d++) Gfx.round(x + cardW - 14 + d * 4, y + 6, 2, 2, 1, gh2 ? TXT : TXT3);
				hits.add(new Hit(x + cardW - 18, Math.max(y + 2, gy), 16, 12, new Runnable() {
					public void run() { selected = m; page = SETTINGS; scroll = 0; }
				}));
			}
			hits.add(new Hit(x, Math.max(y, gy), cardW, Math.min(y + cardH, gy + gh) - Math.max(y, gy), new Runnable() {
				public void run() { m.toggle(); }
			}));
		}
		Gfx.unclip();
		if (list.isEmpty()) Gfx.center("No mods found", cx + cw / 2, gy + 30, TXT3);
	}

	// ---------------- settings page

	private void drawSettings(int mx, int my, final Module m, boolean back) {
		int y = cy;
		if (back) {
			boolean hover = mx >= cx && mx < cx + 44 && my >= y && my < y + 16;
			Gfx.round(cx, y, 44, 16, 5, hover ? 0x38FFFFFF : 0x20FFFFFF);
			Gfx.icon(Icons.LEFT, cx + 5, y + 4, 8, TXT2);
			Gfx.text("Back", cx + 16, y + 4, TXT2);
			hits.add(new Hit(cx, y, 44, 16, new Runnable() { public void run() { page = MODS; selected = null; scroll = 0; } }));
			Gfx.icon(Icons.forModule(m.id), cx + 50, y + 3, 10, Theme.LABEL);
			Gfx.text(m.name, cx + 64, y + 4, Theme.LABEL);
			y += 22;
			// enabled row
			drawToggleRow(mx, my, y, "Enabled", m.enabled, new Runnable() { public void run() { m.toggle(); } });
			y += 24;
		} else {
			Gfx.text("Settings", cx, y + 4, Theme.LABEL);
			y += 22;
		}

		int viewH = cy + ch - y;
		maxScroll = Math.max(0, m.settings.size() * 24 - viewH);
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		Gfx.clip(cx, y, cw, viewH);
		int ry = y - scroll;
		for (final Setting s : m.settings) {
			if (ry + 22 >= y && ry <= y + viewH) {
				if (s.isBool) {
					drawToggleRow(mx, my, ry, s.name, s.asBool(), new Runnable() { public void run() { s.toggle(); GlassConfig.save(); } });
				} else {
					drawSliderRow(mx, my, ry, new SettingSlider(s));
				}
			}
			ry += 24;
		}
		Gfx.unclip();

		if (!back) {
			int ky = cy + ch - 10;
			Gfx.text("Menu key: " + Keyboard.getKeyName(Keybinds.MENU.getKeyCode()), cx, ky, TXT3);
		}
	}

	private void drawToggleRow(int mx, int my, int y, String name, boolean on, Runnable action) {
		boolean hover = mx >= cx && mx < cx + cw && my >= y && my < y + 22;
		Gfx.panel(cx, y, cw, 22, 5, hover ? 0x30FFFFFF : 0x1CFFFFFF, 0x10FFFFFF, 0x18FFFFFF);
		Gfx.text(name, cx + 8, y + 7, TXT);
		float a = ease("t" + name, on ? 1f : 0f);
		int px = cx + cw - 30;
		Gfx.round(px, y + 6, 22, 10, 5, Gfx.lerp(0x50FFFFFF, Theme.PURPLE, a));
		Gfx.round(px + 1 + Math.round(a * 12), y + 7, 8, 8, 4, 0xFFFFFFFF);
		hits.add(new Hit(cx, y, cw, 22, action));
	}

	private void drawSliderRow(int mx, int my, int y, final Slider s) {
		Gfx.panel(cx, y, cw, 22, 5, 0x1CFFFFFF, 0x10FFFFFF, 0x18FFFFFF);
		Gfx.text(Gfx.trim(s.name(), cw - 170), cx + 8, y + 7, TXT);
		int tw = Math.min(100, cw - 170 > 40 ? 100 : 60);
		int tx = cx + cw - tw - 58, ty = y + 10;
		float f = (float) ((s.get() - s.min()) / (s.max() - s.min()));
		Gfx.round(tx, ty, tw, 3, 1, 0x50FFFFFF);
		Gfx.round(tx, ty, Math.max(2, Math.round(tw * f)), 3, 1, Theme.PURPLE);
		Gfx.round(tx + Math.round(tw * f) - 3, ty - 2, 6, 7, 3, 0xFFFFFFFF);
		Gfx.right(s.label(), cx + cw - 8, y + 7, TXT2);
		final int ftx = tx, ftw = tw;
		hits.add(new Hit(tx - 4, y, tw + 8, 22, new Runnable() {
			public void run() { dragging = s; dragX = ftx; dragW = ftw; updateDrag(Mouse.getX() * width / mc.displayWidth); }
		}));
	}

	private void updateDrag(int mx) {
		if (dragging == null) return;
		float f = Math.max(0f, Math.min(1f, (mx - dragX) / (float) dragW));
		double v = dragging.min() + (dragging.max() - dragging.min()) * f;
		if (dragging.integer()) v = Math.round(v);
		else v = Math.round(v * 100.0) / 100.0;
		dragging.set(v);
	}

	// ---------------- video page

	private void applyRenderers() { if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers(); }

	private void resizeGui() {
		ScaledResolution sr = new ScaledResolution(mc);
		setWorldAndResolution(mc, sr.getScaledWidth(), sr.getScaledHeight());
	}

	/** Section header on the Video page. */
	private static final class VHeader {
		final String title; final int icon;
		VHeader(String title, int icon) { this.title = title; this.icon = icon; }
	}

	private static java.util.concurrent.Callable<Boolean> bool(final Setting st) {
		return new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return st.asBool(); } };
	}

	private java.util.List<Object> buildVideoRows() {
		final GameSettings o = mc.gameSettings;
		java.util.List<Object> r = new ArrayList<Object>();

		r.add(new VHeader("General", Icons.MONITOR));
		r.add(new VSlider("Render distance", 2, 32, new java.util.concurrent.Callable<Double>() { public Double call() { return (double) o.renderDistanceChunks; } },
			new DoubleSink() { public void set(double v) { o.renderDistanceChunks = (int) v; } },
			new Fmt() { public String f(double v) { return (int) v + " chunks"; } }));
		r.add(new VSlider("Field of view", 30, 110, new java.util.concurrent.Callable<Double>() { public Double call() { return (double) o.fovSetting; } },
			new DoubleSink() { public void set(double v) { o.fovSetting = (float) v; } },
			new Fmt() { public String f(double v) { return String.valueOf((int) v); } }));
		r.add(new VSlider("Brightness", 0, 100, new java.util.concurrent.Callable<Double>() { public Double call() { return (double) Math.min(100f, o.gammaSetting * 100f); } },
			new DoubleSink() { public void set(double v) { o.gammaSetting = (float) (v / 100.0); } },
			new Fmt() { public String f(double v) { return v <= 0 ? "Moody" : v >= 100 ? "Bright" : (int) v + "%"; } }));
		r.add(new VSlider("Mipmap levels", 0, 4, new java.util.concurrent.Callable<Double>() { public Double call() { return (double) o.mipmapLevels; } },
			new DoubleSink() { public void set(double v) {
				int n = (int) v;
				if (n != o.mipmapLevels) { o.mipmapLevels = n; mc.getTextureMapBlocks().setMipmapLevels(n); mc.scheduleResourcesRefresh(); }
			} },
			new Fmt() { public String f(double v) { return v == 0 ? "Off" : String.valueOf((int) v); } }));
		r.add(new VCycle("GUI scale", new String[] { "Auto", "Small", "Normal", "Large" }, new java.util.concurrent.Callable<Integer>() { public Integer call() { return o.guiScale; } },
			new Runnable() { public void run() { o.guiScale = (o.guiScale + 1) % 4; resizeGui(); } }));
		r.add(new VToggle("Fancy graphics", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return o.fancyGraphics; } },
			new Runnable() { public void run() { o.fancyGraphics = !o.fancyGraphics; applyRenderers(); } }));
		r.add(new VCycle("Clouds", new String[] { "Off", "Fast", "Fancy" }, new java.util.concurrent.Callable<Integer>() { public Integer call() { return o.clouds; } },
			new Runnable() { public void run() { o.clouds = (o.clouds + 1) % 3; } }));
		r.add(new VToggle("View bobbing", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return o.viewBobbing; } },
			new Runnable() { public void run() { o.viewBobbing = !o.viewBobbing; } }));
		r.add(new VToggle("Fullscreen", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return mc.isFullScreen(); } },
			new Runnable() { public void run() { mc.toggleFullscreen(); } }));

		r.add(new VHeader("Optimization", Icons.BOLT));
		r.add(ModuleManager.ENTITY_CULLING);
		r.add(ModuleManager.ENTITY_CULLING.get("distance"));
		r.add(ModuleManager.ENTITY_CULLING.get("occlusion"));
		r.add(ModuleManager.ADV_BLOCK_CULLING);
		r.add(ModuleManager.ADV_BLOCK_CULLING.get("distance"));
		r.add(ModuleManager.ADV_BLOCK_CULLING.get("enclosed"));
		r.add(ModuleManager.OCCLUSION_CULLING);
		r.add(ModuleManager.ANTI_ALIASING);
		r.add(ModuleManager.MOTION_BLUR);
		r.add(ModuleManager.MOTION_BLUR.get("strength"));
		r.add(ModuleManager.FRAME_GEN);
		r.add(new VToggle("VSync", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return o.enableVsync; } },
			new Runnable() { public void run() { o.enableVsync = !o.enableVsync; Display.setVSyncEnabled(o.enableVsync); } }));
		r.add(new VSlider("Max framerate", 10, 260, new java.util.concurrent.Callable<Double>() { public Double call() { return (double) o.limitFramerate; } },
			new DoubleSink() { public void set(double v) { o.limitFramerate = (int) v; } },
			new Fmt() { public String f(double v) { return v >= 260 ? "Unlimited" : (int) v + " fps"; } }));
		r.add(new VToggle("Entity shadows", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return o.entityShadows; } },
			new Runnable() { public void run() { o.entityShadows = !o.entityShadows; } }));
		r.add(new VCycle("Smooth lighting", new String[] { "Off", "Minimum", "Maximum" }, new java.util.concurrent.Callable<Integer>() { public Integer call() { return o.ambientOcclusion; } },
			new Runnable() { public void run() { o.ambientOcclusion = (o.ambientOcclusion + 1) % 3; applyRenderers(); } }));
		r.add(new VToggle("Use VBOs", new java.util.concurrent.Callable<Boolean>() { public Boolean call() { return o.useVbo; } },
			new Runnable() { public void run() { o.useVbo = !o.useVbo; applyRenderers(); } }));
		r.add(ModuleManager.DYNAMIC_RENDER);
		r.add(ModuleManager.FPS_STABILIZER);
		r.add(ModuleManager.FPS_STABILIZER.get("cap"));
		r.add(ModuleManager.VSYNC);
		r.add(ModuleManager.POWER_SAVER);
		r.add(ModuleManager.POWER_SAVER.get("cap"));
		r.add(ModuleManager.POWER_SAVER.get("bg"));
		r.add(ModuleManager.POWER_SAVER.get("menus"));
		r.add(ModuleManager.MEMORY_CLEANUP);
		r.add(ModuleManager.MEMORY_CLEANUP.get("threshold"));

		r.add(new VHeader("Particles", Icons.SPARKLES));
		r.add(new VCycle("Particles", new String[] { "All", "Decreased", "Minimal" }, new java.util.concurrent.Callable<Integer>() { public Integer call() { return o.particleSetting; } },
			new Runnable() { public void run() { o.particleSetting = (o.particleSetting + 1) % 3; } }));
		r.add(ModuleManager.VIDEO_EXTRA.get("no_particles"));
		r.add(ModuleManager.PARTICLES);
		r.add(ModuleManager.PARTICLE_LIMIT);
		r.add(ModuleManager.PARTICLE_LIMIT.get("cap"));
		r.add(ModuleManager.PARTICLE_LIMIT.get("distance_on"));
		r.add(ModuleManager.PARTICLE_LIMIT.get("distance"));

		r.add(new VHeader("World", Icons.GLOBE));
		r.add(ModuleManager.VIDEO_EXTRA.get("no_weather"));
		r.add(ModuleManager.FULLBRIGHT);
		r.add(ModuleManager.ITEM_PHYSICS);
		r.add(ModuleManager.SKIN_3D);
		r.add(ModuleManager.SKIN_3D.get("depth"));
		r.add(ModuleManager.BLOCK_OUTLINE);
		return r;
	}

	private void drawVideo(int mx, int my) {
		if (videoRows == null) videoRows = buildVideoRows();
		Gfx.icon(Icons.MONITOR, cx, cy + 3, 10, Theme.LABEL);
		Gfx.text("Video", cx + 14, cy + 4, Theme.LABEL);
		int y0 = cy + 22, viewH = cy + ch - y0;

		int total = 0;
		for (Object row : videoRows) total += row instanceof VHeader ? 20 : 24;
		maxScroll = Math.max(0, total - viewH);
		scroll = Math.max(0, Math.min(maxScroll, scroll));

		Gfx.clip(cx, y0, cw, viewH);
		int ry = y0 - scroll;
		for (final Object row : videoRows) {
			int rh = row instanceof VHeader ? 20 : 24;
			if (ry + rh >= y0 && ry <= y0 + viewH) {
				if (row instanceof VHeader) {
					VHeader h = (VHeader) row;
					Gfx.icon(h.icon, cx + 2, ry + 9, 9, Theme.LABEL);
					Gfx.bold(h.title, cx + 15, ry + 10, TXT);
					Gfx.box(cx + 18 + Gfx.width(h.title) + 4, ry + 15, Math.max(0, cw - Gfx.width(h.title) - 24), 1, 0x20FFFFFF);
				} else if (row instanceof Module) {
					final Module m = (Module) row;
					drawToggleRow(mx, my, ry, m.name, m.enabled, new Runnable() { public void run() { m.toggle(); } });
				} else if (row instanceof Setting) {
					final Setting st = (Setting) row;
					if (st.isBool) drawToggleRow(mx, my, ry, st.name, st.asBool(), new Runnable() { public void run() { st.toggle(); GlassConfig.save(); } });
					else drawSliderRow(mx, my, ry, new SettingSlider(st));
				} else if (row instanceof VToggle) {
					final VToggle t = (VToggle) row;
					drawToggleRow(mx, my, ry, t.name, t.on(), t.flip);
				} else if (row instanceof VCycle) {
					final VCycle c = (VCycle) row;
					boolean hover = mx >= cx && mx < cx + cw && my >= ry && my < ry + 22;
					Gfx.panel(cx, ry, cw, 22, 5, hover ? 0x30FFFFFF : 0x1CFFFFFF, 0x10FFFFFF, 0x18FFFFFF);
					Gfx.text(c.name, cx + 8, ry + 7, TXT);
					Gfx.right(c.label(), cx + cw - 8, ry + 7, Theme.LABEL);
					hits.add(new Hit(cx, Math.max(ry, y0), cw, 22, c.next));
				} else {
					drawSliderRow(mx, my, ry, (VSlider) row);
				}
			}
			ry += rh;
		}
		Gfx.unclip();
	}

	// ---------------- profiles / themes / about

	private void drawProfiles(int mx, int my) {
		Gfx.text("Profiles", cx, cy + 4, Theme.LABEL);
		Gfx.text("Save which mods are on and all their settings.", cx, cy + 16, TXT3);
		for (int i = 0; i < Profiles.SLOTS; i++) {
			final int slot = i;
			int y = cy + 34 + i * 30;
			Gfx.panel(cx, y, cw, 26, 6, 0x24FFFFFF, 0x10FFFFFF, 0x18FFFFFF);
			Gfx.text("Profile " + (i + 1), cx + 9, y + 5, TXT);
			Gfx.text(Profiles.has(i) ? "Saved" : "Empty", cx + 9, y + 15, Profiles.has(i) ? Theme.LABEL : TXT3);
			button(mx, my, cx + cw - 100, y + 5, 46, 16, "Save", true, new Runnable() { public void run() { Profiles.save(slot); } });
			button(mx, my, cx + cw - 50, y + 5, 46, 16, "Load", Profiles.has(i), new Runnable() { public void run() { Profiles.load(slot); } });
		}
	}

	private void button(int mx, int my, int x, int y, int w, int h, String label, boolean enabled, Runnable action) {
		boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
		Gfx.round(x, y, w, h, 5, enabled ? (hover ? Gfx.alpha(Theme.PURPLE, 0.9f) : Gfx.alpha(Theme.PURPLE, 0.6f)) : 0x20FFFFFF);
		Gfx.center(label, x + w / 2, y + (h - 8) / 2, enabled ? TXT : TXT3);
		if (enabled) hits.add(new Hit(x, y, w, h, action));
	}

	private void drawThemes(int mx, int my) {
		Gfx.text("Themes", cx, cy + 4, Theme.LABEL);
		Gfx.text("Pick the accent colour.", cx, cy + 16, TXT3);
		int sw = 56, sh = 40, gap = 6, cols = Math.max(1, (cw + gap) / (sw + gap));
		for (int i = 0; i < Theme.NAMES.length; i++) {
			final int idx = i;
			int x = cx + (i % cols) * (sw + gap), y = cy + 34 + (i / cols) * (sh + gap);
			boolean sel = Theme.index == i;
			boolean hover = mx >= x && mx < x + sw && my >= y && my < y + sh;
			Gfx.panel(x, y, sw, sh, 6, hover ? 0x38FFFFFF : 0x24FFFFFF, 0x10FFFFFF, sel ? 0xFFFFFFFF : 0x20FFFFFF);
			Gfx.round(x + sw / 2 - 8, y + 6, 16, 16, 8, Theme.ACCENT[i]);
			Gfx.center(Theme.NAMES[i], x + sw / 2, y + 27, sel ? TXT : TXT2);
			hits.add(new Hit(x, y, sw, sh, new Runnable() { public void run() { Theme.set(idx); GlassConfig.save(); } }));
		}
	}

	private void drawAbout() {
		Gfx.text("Glass Client for Forge 1.8.9", cx, cy + 4, Theme.LABEL);
		String[] lines = {
			"Menu: " + Keyboard.getKeyName(Keybinds.MENU.getKeyCode()) + "  (change in Controls)",
			"Zoom: " + Keyboard.getKeyName(Keybinds.ZOOM.getKeyCode()) + " (hold, scroll to adjust)",
			"Freelook: " + Keyboard.getKeyName(Keybinds.FREELOOK.getKeyCode()) + " (hold)",
			"Toggle Sprint: " + Keyboard.getKeyName(Keybinds.SPRINT.getKeyCode()),
			"Fullbright: " + Keyboard.getKeyName(Keybinds.FULLBRIGHT.getKeyCode()),
			"",
			"Config file: .minecraft/config/glass-client.json" };
		for (int i = 0; i < lines.length; i++) Gfx.text(lines[i], cx, cy + 24 + i * 12, TXT2);
	}

	// ------------------------------------------------------------ input

	@Override
	protected void mouseClicked(int mx, int my, int btn) throws IOException {
		super.mouseClicked(mx, my, btn);
		if (btn != 0) return;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (h.in(mx, my)) { h.action.run(); return; }
		}
	}

	@Override
	protected void mouseClickMove(int mx, int my, int btn, long time) {
		if (dragging != null) updateDrag(mx);
	}

	@Override
	protected void mouseReleased(int mx, int my, int state) {
		super.mouseReleased(mx, my, state);
		if (dragging != null) { dragging = null; GlassConfig.save(); }
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int d = Mouse.getEventDWheel();
		if (d != 0) scroll = Math.max(0, Math.min(maxScroll, scroll - Integer.signum(d) * 20));
	}

	@Override
	protected void keyTyped(char c, int key) throws IOException {
		if (key == Keyboard.KEY_ESCAPE || (key == Keybinds.MENU.getKeyCode() && !(page == MODS && !query.isEmpty()))) {
			if (page == SETTINGS && key == Keyboard.KEY_ESCAPE) { page = MODS; selected = null; return; }
			close();
			return;
		}
		if (page != MODS) return;
		if (key == Keyboard.KEY_BACK) {
			if (!query.isEmpty()) { query = query.substring(0, query.length() - 1); scroll = 0; }
		} else if (ChatAllowedCharacters.isAllowedCharacter(c) && query.length() < 24) {
			query += c;
			scroll = 0;
		}
	}
}
