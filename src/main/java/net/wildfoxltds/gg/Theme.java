package net.wildfoxltds.gg;

/** Accent colors. Theme.PURPLE is the main accent (purple by default), Theme.LABEL a lighter version. */
public final class Theme {
	public static final String[] NAMES = { "Purple", "Blue", "Pink", "Green", "Orange", "Red" };
	public static final int[] ACCENT = { 0xFF8B5CF6, 0xFF3B6CFF, 0xFFEC4899, 0xFF22C55E, 0xFFF97316, 0xFFEF4444 };
	public static final int[] LIGHT = { 0xFFB794FF, 0xFF8FB0FF, 0xFFF9A8D4, 0xFF86EFAC, 0xFFFDBA74, 0xFFFCA5A5 };

	public static int index = 0;
	public static int PURPLE = ACCENT[0];
	public static int LABEL = LIGHT[0];

	private Theme() {}

	public static void set(int i) {
		index = Math.max(0, Math.min(NAMES.length - 1, i));
		PURPLE = ACCENT[index];
		LABEL = LIGHT[index];
	}
}
