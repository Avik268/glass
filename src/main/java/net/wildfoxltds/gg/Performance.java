package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.util.Map;

public final class Performance {
	private static final Map<String, Double> ORIG = GlassConfig.ORIGINALS;

	private static double fps, avgFps;
	private static int frames;
	private static long windowStart = System.nanoTime();
	private static long frameCount;
	private static int ticks, worldTicks, renderCd, vsyncCd;

	// optimizer
	private static int memTicks;
	private static long lastGc;

	private Performance() {}

	/** Called once per rendered frame. */
	public static void onFrame() {
		frameCount++;
		frames++;
		long now = System.nanoTime();
		long dt = now - windowStart;
		if (dt >= 1000000000L) {
			fps = frames * 1e9 / dt;
			avgFps = avgFps == 0 ? fps : avgFps + (fps - avgFps) * 0.25; // smoothed, ignores single dips
			frames = 0;
			windowStart = now;
		}
	}

	public static int fps() { return (int) fps; }
	public static double avg() { return avgFps; }
	public static long frame() { return frameCount; }

	/** Called every client tick (20 per second). */
	public static void tick(Minecraft mc) {
		ticks++;
		if (mc.thePlayer == null) worldTicks = 0; else worldTicks++;
		if (renderCd > 0) renderCd--;
		if (vsyncCd > 0) vsyncCd--;

		boolean ready = mc.thePlayer != null && worldTicks > 400 && avgFps > 0; // 20 s warm-up after joining

		if (dynamicRenderDistance(mc, ready && renderCd <= 0)) renderCd = 300; // max one change / 15 s
		smartParticles(mc, ready && ticks % 60 == 0);
		framerate(mc);
		if (smartVsync(mc, ready && vsyncCd <= 0)) vsyncCd = 200;
		memory(mc);
	}

	// ---------- helpers ----------

	private static void remember(String key, double value) {
		if (!ORIG.containsKey(key)) { ORIG.put(key, value); GlassConfig.save(); }
	}

	private static Double take(String key) {
		Double v = ORIG.remove(key);
		if (v != null) GlassConfig.save();
		return v;
	}

	private static int step(int current, int min, int max, double target) {
		if (avgFps < target * 0.85) return Math.max(min, current - 1);
		if (avgFps > target * 1.35) return Math.min(max, current + 1);
		return Math.max(min, Math.min(max, current));
	}

	// ---------- modules (each returns true if it changed something) ----------

	private static boolean dynamicRenderDistance(Minecraft mc, boolean evaluate) {
		Module m = ModuleManager.DYNAMIC_RENDER;
		if (!m.enabled) {
			Double v = take("render");
			if (v != null) mc.gameSettings.renderDistanceChunks = (int) Math.round(v);
			return false;
		}
		remember("render", mc.gameSettings.renderDistanceChunks);
		if (!evaluate) return false;
		int min = (int) Math.round(m.get("min").asNum());
		int max = Math.max(min, (int) Math.round(m.get("max").asNum()));
		int cur = mc.gameSettings.renderDistanceChunks;
		int next = step(cur, min, max, m.get("target").asNum());
		if (next != cur) { mc.gameSettings.renderDistanceChunks = next; return true; }
		return false;
	}

	/** particleSetting in 1.8.9: 0 = all, 1 = decreased, 2 = minimal. */
	private static void smartParticles(Minecraft mc, boolean evaluate) {
		Module m = ModuleManager.PARTICLES;
		if (!m.enabled) {
			Double v = take("particles");
			if (v != null) mc.gameSettings.particleSetting = (int) Math.round(v);
			return;
		}
		int current = mc.gameSettings.particleSetting;
		remember("particles", current);
		if (!evaluate) return;

		int original = (int) Math.round(ORIG.containsKey("particles") ? ORIG.get("particles") : 0.0);
		double t = m.get("target").asNum();
		int want;
		if (avgFps < t * 0.6) want = 2;
		else if (avgFps < t * 0.85) want = 1;
		else if (avgFps > t * 1.2) want = original;
		else want = current;
		want = Math.max(want, original); // never show more than the player's own choice
		if (want != current) mc.gameSettings.particleSetting = want;
	}

	/** FPS Stabilizer and Power Saver both set the frame limit; Power Saver wins when it is on. */
	private static void framerate(Minecraft mc) {
		Module stab = ModuleManager.FPS_STABILIZER;
		Module pow = ModuleManager.POWER_SAVER;

		if (!stab.enabled && !pow.enabled) {
			Double v = take("fpscap");
			if (v != null) mc.gameSettings.limitFramerate = (int) Math.round(v);
			return;
		}
		remember("fpscap", mc.gameSettings.limitFramerate);

		int target;
		if (pow.enabled) {
			target = (int) Math.round(pow.get("cap").asNum());
			if (pow.get("bg").asBool() && !Display.isActive()) target = 10;
			else if (pow.get("menus").asBool() && (mc.thePlayer == null || mc.currentScreen != null))
				target = Math.min(target, 30);
		} else {
			target = (int) Math.round(stab.get("cap").asNum());
		}
		if (mc.gameSettings.limitFramerate != target) mc.gameSettings.limitFramerate = target;
	}

	private static boolean smartVsync(Minecraft mc, boolean evaluate) {
		Module m = ModuleManager.VSYNC;
		if (!m.enabled) {
			Double v = take("vsync");
			if (v != null) setVsync(mc, v >= 0.5);
			return false;
		}
		remember("vsync", mc.gameSettings.enableVsync ? 1 : 0);
		if (!evaluate) return false;
		double refresh = m.get("refresh").asNum();
		if (mc.gameSettings.enableVsync) {
			if (avgFps < refresh * 0.88) { setVsync(mc, false); return true; }
		} else if (avgFps >= refresh * 0.97) {
			setVsync(mc, true);
			return true;
		}
		return false;
	}

	private static void setVsync(Minecraft mc, boolean on) {
		mc.gameSettings.enableVsync = on;
		Display.setVSyncEnabled(on);
	}

	/** Smart memory cleanup: only while you are in a menu (never mid-fight), or when RAM is nearly full. */
	private static void memory(Minecraft mc) {
		Module m = ModuleManager.MEMORY_CLEANUP;
		if (!m.enabled) return;
		if (++memTicks < 100) return; // check every 5 seconds
		memTicks = 0;

		Runtime rt = Runtime.getRuntime();
		double used = (double) (rt.totalMemory() - rt.freeMemory()) / rt.maxMemory();
		double threshold = m.get("threshold").asNum() / 100.0;
		long now = System.currentTimeMillis();
		boolean quiet = mc.thePlayer == null || mc.currentScreen != null;

		boolean calm = used > threshold && quiet && now - lastGc > 30000;
		boolean urgent = used > 0.93 && now - lastGc > 60000;
		if (calm || urgent) {
			lastGc = now;
			System.gc();
		}
	}
}
