package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.List;

/** Caps the number of live particles and (optionally) removes far-away ones. */
public final class ParticleLimiter {
	private static Field layers;
	private static boolean failed;
	private static int ticks;

	private ParticleLimiter() {}

	@SuppressWarnings("unchecked")
	public static void tick(Minecraft mc) {
		Module m = ModuleManager.PARTICLE_LIMIT;
		boolean none = ModuleManager.VIDEO_EXTRA.get("no_particles").asBool();
		if ((!m.enabled && !none) || failed || mc.effectRenderer == null || mc.thePlayer == null) return;
		if (++ticks % (none ? 1 : 4) != 0) return;
		try {
			if (layers == null) layers = ReflectionHelper.findField(EffectRenderer.class, "fxLayers", "field_78876_b");
			List<EntityFX>[][] all = (List<EntityFX>[][]) layers.get(mc.effectRenderer);

			if (none) {
				for (List<EntityFX>[] row : all) for (List<EntityFX> l : row) l.clear();
				return;
			}

			int total = 0;
			for (List<EntityFX>[] row : all) for (List<EntityFX> l : row) total += l.size();

			if (m.get("distance_on").asBool()) {
				double d = m.get("distance").asNum();
				double max = d * d;
				for (List<EntityFX>[] row : all)
					for (List<EntityFX> l : row)
						for (int i = 0; i < l.size(); i++) {
							EntityFX p = l.get(i);
							if (p.getDistanceSqToEntity(mc.thePlayer) > max) p.setDead();
						}
			}

			int cap = (int) Math.round(m.get("cap").asNum());
			if (total > cap) {
				double keep = cap / (double) total;
				for (List<EntityFX>[] row : all)
					for (List<EntityFX> l : row) {
						int drop = l.size() - (int) Math.floor(l.size() * keep);
						if (drop > 0) l.subList(0, Math.min(drop, l.size())).clear(); // oldest first
					}
			}
		} catch (Throwable t) {
			failed = true;
			GlassClient.LOGGER.warn("Particle limiter disabled (could not reach the particle lists)", t);
		}
	}
}
