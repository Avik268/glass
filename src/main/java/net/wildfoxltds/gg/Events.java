package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/** Every event hook of the client in one place. */
public final class Events {
	private static final int GLASS_BUTTON = 7331;
	private final Minecraft mc = Minecraft.getMinecraft();

	// ---------------------------------------------------------------- ticks

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent e) {
		if (e.phase != TickEvent.Phase.END) return;
		if (mc.currentScreen == null) {
			while (Keybinds.MENU.isPressed()) GlassClient.openMenu();
		} else {
			Keybinds.drain(Keybinds.MENU);
		}
		Features.tick(mc);
		Performance.tick(mc);
		FrameGen.tick(mc);
		AntiAliasing.tick(mc);
		EntityCulling.tick(mc);
		Hud.tick(mc);
		Tps.tick(mc);
		BlockCulling.tick();
		ParticleLimiter.tick(mc);
		weather();
		AutoReconnect.tick(mc);
	}

	private static final net.minecraftforge.client.IRenderHandler NO_WEATHER = new net.minecraftforge.client.IRenderHandler() {
		@Override
		public void render(float partialTicks, net.minecraft.client.multiplayer.WorldClient world, Minecraft mc) { }
	};

	/** "Disable rain and snow": swaps the world's weather renderer for one that draws nothing. */
	private void weather() {
		if (mc.theWorld == null) return;
		boolean off = ModuleManager.VIDEO_EXTRA.get("no_weather").asBool();
		net.minecraftforge.client.IRenderHandler cur = mc.theWorld.provider.getWeatherRenderer();
		if (off && cur != NO_WEATHER) mc.theWorld.provider.setWeatherRenderer(NO_WEATHER);
		else if (!off && cur == NO_WEATHER) mc.theWorld.provider.setWeatherRenderer(null);
	}

	@SubscribeEvent
	public void onRenderTick(TickEvent.RenderTickEvent e) {
		if (e.phase == TickEvent.Phase.START) {
			Performance.onFrame();
			Hud.poll(mc);
			Features.renderStart(mc);
		} else {
			Features.renderEnd(mc);
		}
	}

	@SubscribeEvent
	public void onConnected(FMLNetworkEvent.ClientConnectedToServerEvent e) {
		AutoReconnect.connected(mc);
	}

	// ---------------------------------------------------------------- input / camera

	@SubscribeEvent
	public void onMouse(MouseEvent e) {
		if (e.dwheel != 0 && Features.zoomScroll(e.dwheel)) e.setCanceled(true); // do not also change the hotbar slot
	}

	@SubscribeEvent
	public void onFov(EntityViewRenderEvent.FOVModifier e) {
		float z = Features.zoomMultiplier();
		if (z != 1f) e.fov *= z;
	}

	// ---------------------------------------------------------------- HUD

	@SubscribeEvent
	public void onOverlay(RenderGameOverlayEvent.Post e) {
		if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
		Hud.render(mc, e.resolution);
	}

	@SubscribeEvent
	public void onAttack(AttackEntityEvent e) {
		if (e.entityPlayer == mc.thePlayer && e.target != null) Hud.onAttack(mc, e.target);
	}

	// ---------------------------------------------------------------- world rendering

	@SubscribeEvent
	public void onRenderLiving(RenderLivingEvent.Pre e) {
		if (EntityCulling.shouldCull(mc, e.entity)) { e.setCanceled(true); return; }
		SkinVoxels.prepare(mc, e.entity, e.renderer); // 3D skins: swaps the flat skin layers for cubes
	}

	@SubscribeEvent
	public void onRenderLivingPost(RenderLivingEvent.Post e) {
		SkinVoxels.finish();
	}

	@SubscribeEvent
	public void onNametag(RenderLivingEvent.Specials.Pre e) {
		EntityLivingBase ent = e.entity;
		if (ent instanceof EntityPlayer && Nametag.draw(mc, ent, e.x, e.y, e.z)) e.setCanceled(true);
	}

	@SubscribeEvent
	public void onBlockHighlight(DrawBlockHighlightEvent e) {
		BlockOutline.draw(mc, e);
	}

	// ---------------------------------------------------------------- menus

	@SubscribeEvent
	public void onGuiOpen(GuiOpenEvent e) {
		if (e.gui != null && e.gui.getClass() == GuiMainMenu.class && ModuleManager.PREFERENCES.get("title").asBool()) {
			e.gui = new net.wildfoxltds.gg.gui.GlassTitleScreen();
		}
	}

	@SubscribeEvent
	public void onGuiInit(GuiScreenEvent.InitGuiEvent.Post e) {
		if (!ModuleManager.PREFERENCES.get("pausebtn").asBool()) return;
		if (e.gui instanceof GuiIngameMenu || e.gui instanceof GuiMainMenu) {
			e.buttonList.add(new GuiButton(GLASS_BUTTON, 4, 4, 60, 20, "Glass"));
		}
	}

	@SubscribeEvent
	public void onGuiAction(GuiScreenEvent.ActionPerformedEvent.Pre e) {
		if (e.button.id == GLASS_BUTTON && (e.gui instanceof GuiIngameMenu || e.gui instanceof GuiMainMenu)) {
			mc.displayGuiScreen(new net.wildfoxltds.gg.gui.GlassScreen(e.gui));
			e.setCanceled(true);
			return;
		}
		// the pause menu's Disconnect / Save and Quit button has id 1
		if (e.gui instanceof GuiIngameMenu && e.button.id == 1 && LeaveCheck.intercept(mc)) e.setCanceled(true);
	}

	@SubscribeEvent
	public void onGuiDraw(GuiScreenEvent.DrawScreenEvent.Post e) {
		if (!(e.gui instanceof GuiDisconnected)) return;
		String s = AutoReconnect.status();
		if (s != null) Gfx.center(s, e.gui.width / 2, e.gui.height - 24, 0xFFFFFFFF);
	}
}
