package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Skips drawing entities that are too far away, or hidden behind blocks. Visibility is re-checked a few times a second. */
public final class EntityCulling {
	private static final Set<Integer> HIDDEN = new HashSet<Integer>();
	private static int ticks;

	private EntityCulling() {}

	public static void tick(Minecraft mc) {
		Module m = ModuleManager.ENTITY_CULLING;
		if (mc.theWorld == null || mc.thePlayer == null || !m.enabled || !m.get("occlusion").asBool()) {
			if (!HIDDEN.isEmpty()) HIDDEN.clear();
			return;
		}
		if (++ticks % 3 != 0) return;

		EntityPlayerSP p = mc.thePlayer;
		double max = m.get("distance").asNum();
		double maxSq = max * max;
		Vec3 eye = new Vec3(p.posX, p.posY + p.getEyeHeight(), p.posZ);
		HIDDEN.clear();
		int budget = 96;
		for (Object o : mc.theWorld.loadedEntityList) {
			if (!(o instanceof EntityLivingBase) || o == p) continue;
			Entity e = (Entity) o;
			double d2 = p.getDistanceSqToEntity(e);
			if (d2 > maxSq || d2 < 25) continue; // beyond range is handled by distance, and never hide close entities
			if (budget-- <= 0) break;
			if (!visible(mc, eye, e)) HIDDEN.add(e.getEntityId());
		}
	}

	private static boolean visible(Minecraft mc, Vec3 eye, Entity e) {
		double[] h = { 0.9, 0.5, 0.1 };
		for (double f : h) {
			Vec3 to = new Vec3(e.posX, e.posY + e.height * f, e.posZ);
			if (mc.theWorld.rayTraceBlocks(eye, to, false, true, false) == null) return true;
		}
		return false;
	}

	public static boolean shouldCull(Minecraft mc, EntityLivingBase e) {
		Module m = ModuleManager.ENTITY_CULLING;
		if (!m.enabled || mc.thePlayer == null) return false;
		if (e == mc.thePlayer || e == mc.getRenderViewEntity()) return false;
		double max = m.get("distance").asNum();
		if (mc.thePlayer.getDistanceSqToEntity(e) > max * max) return true;
		return HIDDEN.contains(e.getEntityId());
	}
}
