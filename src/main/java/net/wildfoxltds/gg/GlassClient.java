package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityItem;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = GlassClient.MODID, name = "Glass Client", version = "1.0.0", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class GlassClient {
	public static final String MODID = "glassclient";
	public static final Logger LOGGER = LogManager.getLogger("GlassClient");

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event) {
		// Item Physics: the dropped-item renderer has to be registered before the render manager is built
		RenderingRegistry.registerEntityRenderingHandler(EntityItem.class, new IRenderFactory<EntityItem>() {
			@Override
			public Render<? super EntityItem> createRenderFor(RenderManager manager) {
				return new ItemPhysics(manager, Minecraft.getMinecraft().getRenderItem());
			}
		});
	}

	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event) {
		BlockCulling.install(); // wrap tile-entity renderers once every mod has registered its own
	}

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		Keybinds.init();
		GlassConfig.load();
		Theme.set(Theme.index);

		Events events = new Events();
		MinecraftForge.EVENT_BUS.register(events);
		FMLCommonHandler.instance().bus().register(events); // 1.8.9: tick and network events live on the FML bus
		SkinVoxels.install();
		LOGGER.info("Glass Client loaded");
	}

	public static void openMenu() {
		Minecraft mc = Minecraft.getMinecraft();
		mc.displayGuiScreen(new net.wildfoxltds.gg.gui.GlassScreen(mc.currentScreen));
	}
}
