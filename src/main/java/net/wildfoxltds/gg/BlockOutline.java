package net.wildfoxltds.gg;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;

import java.awt.Color;

/** Draws the box around the targeted block in a custom colour. */
public final class BlockOutline {
	private BlockOutline() {}

	public static void draw(Minecraft mc, DrawBlockHighlightEvent e) {
		Module m = ModuleManager.BLOCK_OUTLINE;
		MovingObjectPosition target = e.target;
		if (!m.enabled || target == null || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || e.subID != 0) return;

		EntityPlayer player = e.player;
		World world = player.worldObj;
		BlockPos pos = target.getBlockPos();
		Block block = world.getBlockState(pos).getBlock();
		if (block.getMaterial() == Material.air || !world.getWorldBorder().contains(pos)) return;

		float r, g, b;
		if (m.get("rainbow").asBool()) {
			int c = Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000f, 0.75f, 1f);
			r = ((c >> 16) & 255) / 255f; g = ((c >> 8) & 255) / 255f; b = (c & 255) / 255f;
		} else {
			r = (float) m.get("red").asNum() / 255f;
			g = (float) m.get("green").asNum() / 255f;
			b = (float) m.get("blue").asNum() / 255f;
		}
		float a = (float) m.get("opacity").asNum();

		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(r, g, b, a);
		org.lwjgl.opengl.GL11.glLineWidth(2.0F);
		GlStateManager.disableTexture2D();
		GlStateManager.depthMask(false);

		block.setBlockBoundsBasedOnState(world, pos);
		double dx = player.lastTickPosX + (player.posX - player.lastTickPosX) * e.partialTicks;
		double dy = player.lastTickPosY + (player.posY - player.lastTickPosY) * e.partialTicks;
		double dz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * e.partialTicks;
		AxisAlignedBB bb = block.getSelectedBoundingBox(world, pos).expand(0.002, 0.002, 0.002).offset(-dx, -dy, -dz);
		RenderGlobal.drawSelectionBoundingBox(bb);

		GlStateManager.depthMask(true);
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1f, 1f, 1f, 1f);
		e.setCanceled(true); // replace the vanilla outline
	}
}
