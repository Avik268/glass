package net.wildfoxltds.gg;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Three save slots that remember which mods are on and every mod setting. */
public final class Profiles {
	public static final int SLOTS = 3;
	private static final Map<Integer, Map<String, Double>> DATA = new HashMap<Integer, Map<String, Double>>();

	private Profiles() {}

	public static Map<Integer, Map<String, Double>> all() { return DATA; }

	public static boolean has(int slot) { return DATA.containsKey(slot); }

	public static void save(int slot) {
		Map<String, Double> m = new LinkedHashMap<String, Double>();
		for (Module mod : ModuleManager.ALL) {
			if (mod == ModuleManager.PREFERENCES) continue;
			m.put(mod.id + ".enabled", mod.enabled ? 1.0 : 0.0);
			for (Setting s : mod.settings) m.put(mod.id + "." + s.key, s.asNum());
		}
		DATA.put(slot, m);
		GlassConfig.save();
	}

	public static void load(int slot) {
		Map<String, Double> m = DATA.get(slot);
		if (m == null) return;
		for (Module mod : ModuleManager.ALL) {
			if (mod == ModuleManager.PREFERENCES) continue;
			Double e = m.get(mod.id + ".enabled");
			if (e != null) mod.enabled = e >= 0.5;
			for (Setting s : mod.settings) {
				Double v = m.get(mod.id + "." + s.key);
				if (v != null) s.set(v);
			}
		}
		GlassConfig.save();
	}
}
