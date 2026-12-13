package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;

public final class AutoReconnect {
	private static volatile ServerData lastServer;
	private static GuiScreen lastScreen;
	private static boolean waiting;
	private static long due;
	private static int attempts;

	private AutoReconnect() {}

	/** Called when a connection to a server succeeds. */
	public static void connected(Minecraft mc) {
		lastServer = mc.getCurrentServerData();
		attempts = 0;
	}

	public static void tick(Minecraft mc) {
		GuiScreen cur = mc.currentScreen;
		Module m = ModuleManager.AUTO_RECONNECT;
		if (cur != lastScreen) {
			lastScreen = cur;
			if (cur instanceof GuiDisconnected && m.enabled && lastServer != null
				&& attempts < (int) Math.round(m.get("attempts").asNum())) {
				waiting = true;
				due = System.currentTimeMillis() + (long) (m.get("delay").asNum() * 1000);
			} else waiting = false;
		}
		if (waiting && cur instanceof GuiDisconnected && m.enabled && System.currentTimeMillis() >= due) {
			waiting = false;
			attempts++;
			mc.displayGuiScreen(new GuiConnecting(new GuiMainMenu(), mc, lastServer));
		}
	}

	/** Text for the disconnect screen, or null. */
	public static String status() {
		if (!waiting) return null;
		long left = Math.max(0, (due - System.currentTimeMillis() + 999) / 1000);
		int max = (int) Math.round(ModuleManager.AUTO_RECONNECT.get("attempts").asNum());
		return "Reconnecting in " + left + "s  (attempt " + (attempts + 1) + "/" + max + ")";
	}
}
