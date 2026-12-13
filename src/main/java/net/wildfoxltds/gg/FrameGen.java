package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;

import java.util.Map;

/** Frame Gen: raises FPS by lowering costly video options in steps, and gives them back when FPS is high enough. */
public final class FrameGen {
	private static final Map<String, Double> ORIG = GlassConfig.ORIGINALS;
	private static int level, cooldown, ticks;
	private static boolean active;

	private FrameGen() {}

	public static void tick(Minecraft mc) {
		Module m = ModuleManager.FRAME_GEN;
		GameSettings o = mc.gameSettings;

		if (!m.enabled) {
			if (active) restore(o);
			return;
		}
		if (!active) {
			active = true;
			level = 0;
			ORIG.put("fg_shadows", o.entityShadows ? 1.0 : 0.0);
			ORIG.put("fg_fancy", o.fancyGraphics ? 1.0 : 0.0);
			ORIG.put("fg_clouds", (double) o.clouds);
			ORIG.put("fg_particles", (double) o.particleSetting);
			ORIG.put("fg_render", (double) o.renderDistanceChunks);
			GlassConfig.save();
		}
		if (mc.thePlayer == null || Performance.avg() <= 0) return;
		if (cooldown > 0) { cooldown--; return; }
		if (++ticks < 40) return; // look at FPS every 2 seconds
		ticks = 0;

		int max = (int) Math.round(m.get("strength").asNum()) + (m.get("auto").asBool() ? 1 : 0);
		double target = m.get("target").asNum();
		if (Performance.avg() < target * 0.9 && level < Math.min(5, max)) { level++; apply(o); cooldown = 60; }
		else if (Performance.avg() > target * 1.5 && level > 0) { level--; apply(o); cooldown = 100; }
	}

	private static void apply(GameSettings o) {
		o.entityShadows = level >= 1 ? false : ORIG.get("fg_shadows") >= 0.5;
		o.particleSetting = level >= 2 ? Math.max(1, (int) Math.round(ORIG.get("fg_particles"))) : (int) Math.round(ORIG.get("fg_particles"));
		o.clouds = level >= 3 ? 0 : (int) Math.round(ORIG.get("fg_clouds"));
		o.fancyGraphics = level >= 3 ? false : ORIG.get("fg_fancy") >= 0.5;
		int rd = (int) Math.round(ORIG.get("fg_render"));
		if (level >= 4) rd = Math.max(4, rd - 2);
		if (level >= 5) { rd = Math.max(4, rd - 4); o.particleSetting = 2; }
		o.renderDistanceChunks = rd;
	}

	private static void restore(GameSettings o) {
		active = false;
		level = 0;
		if (ORIG.containsKey("fg_shadows")) {
			apply(o);
			for (String k : new String[] { "fg_shadows", "fg_fancy", "fg_clouds", "fg_particles", "fg_render" }) ORIG.remove(k);
			GlassConfig.save();
		}
	}
}
