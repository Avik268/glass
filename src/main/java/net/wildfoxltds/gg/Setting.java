package net.wildfoxltds.gg;

public final class Setting {
	public final String key, name;
	public final boolean isBool;
	public final double min, max;
	private double value;

	private Setting(String key, String name, boolean isBool, double min, double max, double def) {
		this.key = key; this.name = name; this.isBool = isBool;
		this.min = min; this.max = max; this.value = def;
	}

	public static Setting bool(String key, String name, boolean def) {
		return new Setting(key, name, true, 0, 1, def ? 1 : 0);
	}

	public static Setting slider(String key, String name, double min, double max, double def) {
		return new Setting(key, name, false, min, max, def);
	}

	public boolean asBool() { return value >= 0.5; }
	public double asNum() { return value; }
	public void set(double v) { value = Math.max(min, Math.min(max, v)); }
	public void toggle() { value = asBool() ? 0 : 1; }
}
