package net.wildfoxltds.gg;

import java.util.HashMap;
import java.util.Map;

/** Saved HUD positions, stored as fractions of the screen so they survive GUI-scale changes. */
public final class HudLayout {
	private static final Map<String, float[]> POS = new HashMap<String, float[]>();

	private HudLayout() {}

	public static boolean has(String id) { return POS.containsKey(id); }

	public static int x(String id, int w, int def) {
		float[] p = POS.get(id);
		return p == null ? def : Math.round(p[0] * w);
	}

	public static int y(String id, int h, int def) {
		float[] p = POS.get(id);
		return p == null ? def : Math.round(p[1] * h);
	}

	public static void set(String id, int x, int y, int w, int h) {
		POS.put(id, new float[] { (float) x / Math.max(1, w), (float) y / Math.max(1, h) });
	}

	public static void clear() { POS.clear(); }

	public static Map<String, float[]> all() { return POS; }
}
