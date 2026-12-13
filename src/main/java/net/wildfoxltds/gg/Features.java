package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

/** Toggle Sprint, Zoom, Freelook and Fullbright. */
public final class Features {
	private static boolean holdingSprint;

	// zoom
	private static boolean zoomHeld;
	private static double zoomFactor = 1.0, curLevel = 0.25;
	private static long lastNs;
	private static float frameZoom = 1f;

	// freelook: the player's real rotation is "locked" for the game tick; for rendering it is swapped to the camera rotation
	private static boolean freelook, swapped;
	private static float lockYaw, lockPitch, camYaw, camPitch, startYaw, startPitch;
	private static int savedView;

	// fullbright
	private static boolean gammaSaved;
	private static float savedGamma;

	private Features() {}

	// ------------------------------------------------------------ per tick

	public static void tick(Minecraft mc) {
		EntityPlayerSP p = mc.thePlayer;
		GameSettings o = mc.gameSettings;

		if (p == null) {
			holdingSprint = false;
			zoomHeld = false;
			if (freelook) { freelook = false; swapped = false; }
			return;
		}
		boolean free = mc.currentScreen == null;

		if (free) {
			while (Keybinds.SPRINT.isPressed()) ModuleManager.SPRINT.toggle();
			while (Keybinds.FULLBRIGHT.isPressed()) ModuleManager.FULLBRIGHT.toggle();
		} else {
			Keybinds.drain(Keybinds.SPRINT);
			Keybinds.drain(Keybinds.FULLBRIGHT);
		}

		// Toggle Sprint
		boolean go = false;
		if (ModuleManager.SPRINT.enabled && free && !o.keyBindSneak.isKeyDown()) {
			boolean fwd = o.keyBindForward.isKeyDown();
			boolean any = fwd || o.keyBindBack.isKeyDown() || o.keyBindLeft.isKeyDown() || o.keyBindRight.isKeyDown();
			go = ModuleManager.SPRINT.get("forward_only").asBool() ? fwd : any;
		}
		if (go) {
			KeyBinding.setKeyBindState(o.keyBindSprint.getKeyCode(), true);
			holdingSprint = true;
		} else if (holdingSprint) {
			KeyBinding.setKeyBindState(o.keyBindSprint.getKeyCode(), false);
			holdingSprint = false;
		}

		// Fullbright
		if (ModuleManager.FULLBRIGHT.enabled) {
			if (!gammaSaved) { savedGamma = o.gammaSetting; gammaSaved = true; }
			if (o.gammaSetting < 100f) o.gammaSetting = 100f;
		} else if (gammaSaved) {
			o.gammaSetting = savedGamma;
			gammaSaved = false;
		}

		// Zoom (hold key)
		setZoom(ModuleManager.ZOOM.enabled && free && Keybinds.ZOOM.isKeyDown());

		// Freelook (hold key)
		boolean want = ModuleManager.FREELOOK.enabled && free && Keybinds.FREELOOK.isKeyDown();
		if (want && !freelook) {
			freelook = true;
			lockYaw = camYaw = p.rotationYaw;
			lockPitch = camPitch = p.rotationPitch;
			savedView = o.thirdPersonView;
			o.thirdPersonView = 1;
		} else if (!want && freelook) {
			freelook = false;
			o.thirdPersonView = savedView;
		}
	}

	// ------------------------------------------------------------ zoom

	private static void setZoom(boolean held) {
		if (held && !zoomHeld) curLevel = ModuleManager.ZOOM.get("level").asNum();
		zoomHeld = held;
	}

	/** Called from the mouse event. Returns true if the scroll was used for zooming. */
	public static boolean zoomScroll(int dwheel) {
		if (!zoomHeld || dwheel == 0 || !ModuleManager.ZOOM.get("scroll").asBool()) return false;
		curLevel = Math.max(0.03, Math.min(0.9, curLevel * Math.pow(0.85, Math.signum(dwheel))));
		return true;
	}

	public static float zoomMultiplier() { return frameZoom; }

	private static void updateZoom() {
		long now = System.nanoTime();
		double dt = lastNs == 0 ? 0.016 : Math.min((now - lastNs) / 1e9, 0.1);
		lastNs = now;
		double target = zoomHeld ? curLevel : 1.0;
		if (ModuleManager.ZOOM.get("smooth").asBool()) zoomFactor += (target - zoomFactor) * (1 - Math.exp(-14 * dt));
		else zoomFactor = target;
		frameZoom = (float) zoomFactor;
	}

	// ------------------------------------------------------------ per frame (RenderTickEvent)

	public static void renderStart(Minecraft mc) {
		updateZoom();
		EntityPlayerSP p = mc.thePlayer;
		if (!freelook || p == null) return;
		swapped = true;
		startYaw = camYaw;
		startPitch = camPitch;
		p.rotationYaw = p.prevRotationYaw = camYaw;
		p.rotationPitch = p.prevRotationPitch = camPitch;
	}

	public static void renderEnd(Minecraft mc) {
		EntityPlayerSP p = mc.thePlayer;
		if (!swapped || p == null) { swapped = false; return; }
		swapped = false;
		Module m = ModuleManager.FREELOOK;
		float k = (float) m.get("sens").asNum();
		float inv = m.get("invert").asBool() ? -1f : 1f;
		// the mouse already changed p.rotation during this frame: scale that change and keep it as the camera
		camYaw = startYaw + (p.rotationYaw - startYaw) * k;
		camPitch = Math.max(-90f, Math.min(90f, startPitch + (p.rotationPitch - startPitch) * k * inv));
		p.rotationYaw = p.prevRotationYaw = lockYaw;
		p.rotationPitch = p.prevRotationPitch = lockPitch;
	}
}
