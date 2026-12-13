package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.ResourceLocation;

/**
 * Post-processing: FXAA and Motion Blur. Only one post shader can run at a time in 1.8.9, so the
 * two modules share a chain (glass_aa_mb_N) when both are on.
 */
public final class AntiAliasing {
	private static String applied;

	private AntiAliasing() {}

	private static String wanted() {
		boolean aa = ModuleManager.ANTI_ALIASING.enabled, mb = ModuleManager.MOTION_BLUR.enabled;
		if (!aa && !mb) return null;
		if (!mb) return "fxaa";
		int s = (int) Math.round(ModuleManager.MOTION_BLUR.get("strength").asNum());
		s = Math.max(1, Math.min(10, s));
		return (aa ? "glass_aa_mb_" : "glass_mb_") + s;
	}

	public static void tick(Minecraft mc) {
		if (mc.entityRenderer == null) return;
		String want = mc.thePlayer != null && OpenGlHelper.shadersSupported ? wanted() : null;

		if (want == null) {
			if (applied != null) {
				if (mc.entityRenderer.isShaderActive()) mc.entityRenderer.stopUseShader();
				applied = null;
			}
			return;
		}
		if (want.equals(applied) && mc.entityRenderer.isShaderActive()) return;
		try {
			mc.entityRenderer.loadShader(new ResourceLocation("shaders/post/" + want + ".json"));
			applied = want;
		} catch (Exception e) {
			GlassClient.LOGGER.warn("Post shader failed: " + want, e);
			ModuleManager.ANTI_ALIASING.enabled = false;
			ModuleManager.MOTION_BLUR.enabled = false;
			applied = null;
		}
	}
}
