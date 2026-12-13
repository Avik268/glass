package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;

/** "Are you sure?" before the Disconnect / Save and Quit button on the pause menu. */
public final class LeaveCheck implements GuiYesNoCallback {
	public static final LeaveCheck INSTANCE = new LeaveCheck();

	private LeaveCheck() {}

	/** Returns true if the click was intercepted. */
	public static boolean intercept(Minecraft mc) {
		Module m = ModuleManager.LEAVE_CHECK;
		if (!m.enabled) return false;
		boolean local = mc.isIntegratedServerRunning();
		if (local && !m.get("singleplayer").asBool()) return false;
		mc.displayGuiScreen(new GuiYesNo(INSTANCE, "Leave this game?", local ? "Your world will be saved." : "You will disconnect from the server.",
			"Leave", "Stay", 0));
		return true;
	}

	@Override
	public void confirmClicked(boolean result, int id) {
		Minecraft mc = Minecraft.getMinecraft();
		if (!result) { mc.displayGuiScreen(new GuiIngameMenu()); return; }
		boolean local = mc.isIntegratedServerRunning();
		mc.theWorld.sendQuittingDisconnectingPacket();
		mc.loadWorld(null);
		if (local) mc.displayGuiScreen(new GuiMainMenu());
		else mc.displayGuiScreen(new GuiMultiplayer(new GuiMainMenu()));
	}
}
