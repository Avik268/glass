package net.wildfoxltds.gg;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Advanced Block Culling + Occlusion Culling for tile entities (chests, signs, banners, skulls...).
 * Every tile-entity renderer is wrapped; the wrapper skips the draw when the block is too far,
 * boxed in by solid blocks, or hidden behind walls.
 */
public final class BlockCulling {
	private static final Map<BlockPos, boolean[]> CACHE = new HashMap<BlockPos, boolean[]>(); // {hiddenByEnclosure, hiddenByWall}
	private static final Map<BlockPos, Integer> STAMP = new HashMap<BlockPos, Integer>();
	private static int tickCounter;

	private BlockCulling() {}

	/** Wraps every registered tile entity renderer. Call once after all mods registered theirs. */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static void install() {
		TileEntityRendererDispatcher d = TileEntityRendererDispatcher.instance;
		Map map = d.mapSpecialRenderers;
		List<Object> keys = new ArrayList<Object>(map.keySet());
		for (Object k : keys) {
			Object r = map.get(k);
			if (r instanceof Wrapper || !(r instanceof TileEntitySpecialRenderer)) continue;
			Wrapper w = new Wrapper((TileEntitySpecialRenderer) r);
			w.setRendererDispatcher(d);
			map.put(k, w);
		}
	}

	public static void tick() {
		tickCounter++;
		if (STAMP.size() > 4096) { STAMP.clear(); CACHE.clear(); }
	}

	static boolean cull(TileEntity te) {
		Module adv = ModuleManager.ADV_BLOCK_CULLING, occ = ModuleManager.OCCLUSION_CULLING;
		if (!adv.enabled && !occ.enabled) return false;
		Minecraft mc = Minecraft.getMinecraft();
		World w = te.getWorld();
		if (w == null || mc.thePlayer == null) return false; // item rendering, not placed in the world

		BlockPos pos = te.getPos();
		if (adv.enabled) {
			double max = adv.get("distance").asNum();
			if (mc.thePlayer.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > max * max) return true;
		}
		if (mc.thePlayer.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 9) return false; // never hide what is next to you

		int interval = occ.enabled ? (int) Math.round(occ.get("interval").asNum()) : 10;
		Integer last = STAMP.get(pos);
		boolean[] c = CACHE.get(pos);
		if (last == null || c == null || tickCounter - last >= interval) {
			c = new boolean[2];
			c[0] = adv.enabled && adv.get("enclosed").asBool() && enclosed(w, pos);
			c[1] = occ.enabled && behindWall(mc, w, pos);
			CACHE.put(pos, c);
			STAMP.put(pos, tickCounter);
		}
		return c[0] || c[1];
	}

	private static boolean enclosed(World w, BlockPos pos) {
		for (EnumFacing f : EnumFacing.values()) {
			Block b = w.getBlockState(pos.offset(f)).getBlock();
			if (!b.isOpaqueCube()) return false;
		}
		return true;
	}

	private static boolean behindWall(Minecraft mc, World w, BlockPos pos) {
		Vec3 eye = new Vec3(mc.thePlayer.posX, mc.thePlayer.posY + mc.thePlayer.getEyeHeight(), mc.thePlayer.posZ);
		double[] heights = { 0.5, 0.95, 0.1 };
		for (double h : heights) {
			Vec3 to = new Vec3(pos.getX() + 0.5, pos.getY() + h, pos.getZ() + 0.5);
			MovingObjectPosition hit = w.rayTraceBlocks(eye, to, false, true, false);
			if (hit == null || hit.getBlockPos().equals(pos)) return false; // visible
		}
		return true;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static final class Wrapper extends TileEntitySpecialRenderer<TileEntity> {
		private final TileEntitySpecialRenderer delegate;

		Wrapper(TileEntitySpecialRenderer delegate) { this.delegate = delegate; }

		@Override
		public void setRendererDispatcher(TileEntityRendererDispatcher d) {
			super.setRendererDispatcher(d);
			delegate.setRendererDispatcher(d);
		}

		@Override
		public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks, int destroyStage) {
			if (cull(te)) return;
			delegate.renderTileEntityAt(te, x, y, z, partialTicks, destroyStage);
		}
	}
}
