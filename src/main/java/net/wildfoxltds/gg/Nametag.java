package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.client.gui.Gui;

/** Replaces the vanilla player nametag with a glass one. Returns true when it drew the tag. */
public final class Nametag {
	private Nametag() {}

	public static boolean draw(Minecraft mc, EntityLivingBase ent, double x, double y, double z) {
		Module m = ModuleManager.NAMETAG;
		if (!m.enabled || !(ent instanceof EntityPlayer) || ent == mc.thePlayer || ent.isInvisible()) return false;
		double dist = ent.getDistanceToEntity(mc.thePlayer);
		if (dist > m.get("distance").asNum()) return false;

		FontRenderer fr = mc.fontRendererObj;
		String name = ent.getDisplayName().getFormattedText();
		String health = m.get("health").asBool() ? "  \u00a7c" + (int) Math.ceil(ent.getHealth() + ent.getAbsorptionAmount()) + "\u2764" : "";
		String text = name + health;
		int w = fr.getStringWidth(text) / 2;

		float scale = 0.016666668F * 1.6F;
		float yOff = ent.height + 0.5F - (ent.isSneaking() ? 0.25F : 0F);

		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y + yOff, (float) z);
		org.lwjgl.opengl.GL11.glNormal3f(0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
		GlStateManager.scale(-scale, -scale, scale);
		GlStateManager.disableLighting();
		GlStateManager.depthMask(false);
		GlStateManager.disableDepth();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

		Gfx.round(-w - 4, -2, w * 2 + 8, 12, 3, 0xA0101018);
		if (m.get("border").asBool()) Gfx.outline(-w - 4, -2, w * 2 + 8, 12, 3, Theme.PURPLE & 0x00FFFFFF | 0xC0000000);
		fr.drawString(text, -w, 0, 0xFFFFFFFF);

		GlStateManager.enableDepth();
		GlStateManager.depthMask(true);
		GlStateManager.enableLighting();
		GlStateManager.disableBlend();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.popMatrix();
		return true;
	}
}
