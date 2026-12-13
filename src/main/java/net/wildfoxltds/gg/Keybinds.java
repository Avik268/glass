package net.wildfoxltds.gg;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public final class Keybinds {
	private static final String CATEGORY = "Glass Client";

	public static final KeyBinding MENU = reg("menu", Keyboard.KEY_RSHIFT);
	public static final KeyBinding SPRINT = reg("sprint", Keyboard.KEY_V);
	public static final KeyBinding ZOOM = reg("zoom", Keyboard.KEY_C);
	public static final KeyBinding FREELOOK = reg("freelook", Keyboard.KEY_LMENU);
	public static final KeyBinding FULLBRIGHT = reg("fullbright", Keyboard.KEY_B);

	private Keybinds() {}

	private static KeyBinding reg(String name, int key) {
		KeyBinding k = new KeyBinding("key.glass." + name, key, CATEGORY);
		ClientRegistry.registerKeyBinding(k);
		return k;
	}

	public static void init() {} // forces class load

	/** Throw away queued presses (used while a screen is open so they do not fire later). */
	public static void drain(KeyBinding k) { while (k.isPressed()) { } }
}
