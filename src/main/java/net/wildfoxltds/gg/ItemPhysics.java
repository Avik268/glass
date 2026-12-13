package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

/** Dropped items lie flat on the ground (blocks sit upright) and tumble while falling. */
public class ItemPhysics extends RenderEntityItem {
	private final RenderItem itemRenderer;

	public ItemPhysics(RenderManager manager, RenderItem itemRenderer) {
		super(manager, itemRenderer);
		this.itemRenderer = itemRenderer;
	}

	@Override
	public void doRender(EntityItem e, double x, double y, double z, float entityYaw, float partialTicks) {
		Module m = ModuleManager.ITEM_PHYSICS;
		ItemStack stack = e.getEntityItem();
		if (!m.enabled || stack == null || stack.getItem() == null) {
			super.doRender(e, x, y, z, entityYaw, partialTicks);
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		IBakedModel model = itemRenderer.getItemModelMesher().getItemModel(stack);
		boolean block = model.isGui3d();
		boolean air = !e.onGround && !e.isInWater();
		float seed = (e.getEntityId() * 47) % 360;

		this.bindTexture(TextureMap.locationBlocksTexture);
		mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);
		GlStateManager.enableRescaleNormal();
		GlStateManager.alphaFunc(516, 0.1F);
		GlStateManager.enableBlend();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1f, 1f, 1f, 1f);

		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		float size = block ? 0.5f : 0.5f;
		if (air && m.get("tumble").asBool()) {
			float t = (e.ticksExisted + partialTicks);
			GlStateManager.translate(0f, 0.2f, 0f);
			GlStateManager.rotate(t * 14f + seed, 0f, 1f, 0f);
			GlStateManager.rotate(t * 20f, 1f, 0f, 0f);
		} else {
			GlStateManager.translate(0f, block ? 0.25f : 0.03f, 0f);
			GlStateManager.rotate(seed, 0f, 1f, 0f);
			if (!block) GlStateManager.rotate(90f, 1f, 0f, 0f); // lie flat
		}
		GlStateManager.scale(size, size, size);
		itemRenderer.renderItem(stack, model);
		GlStateManager.popMatrix();

		GlStateManager.disableRescaleNormal();
		GlStateManager.disableBlend();
		this.bindTexture(TextureMap.locationBlocksTexture);
		mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
	}
}
