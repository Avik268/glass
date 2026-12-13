package net.wildfoxltds.gg;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Module {
	public static final int FEATURES = 1, RENDERING = 2, PERFORMANCE = 3, HUD = 4, HIDDEN = 0;

	public final String id, name, description;
	public final int category;
	public final List<Setting> settings;
	public boolean enabled;

	public Module(String id, String name, String description, int category, boolean enabled, Setting... settings) {
		this.id = id; this.name = name; this.description = description;
		this.category = category; this.enabled = enabled;
		this.settings = Collections.unmodifiableList(Arrays.asList(settings));
	}

	public void toggle() { enabled = !enabled; GlassConfig.save(); }

	public Setting get(String key) {
		for (Setting s : settings) if (s.key.equals(key)) return s;
		throw new IllegalArgumentException(key);
	}
}
