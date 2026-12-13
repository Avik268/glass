package net.wildfoxltds.gg;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
	private static final int F = Module.FEATURES, R = Module.RENDERING, P = Module.PERFORMANCE, H = Module.HUD;

	// ---------- Features ----------
	public static final Module SPRINT = new Module("toggle_sprint", "Toggle Sprint",
		"Always sprint while moving", F, false,
		Setting.bool("forward_only", "Forward movement only", true));

	public static final Module ZOOM = new Module("zoom", "Zoom",
		"Hold the zoom key to zoom in", F, true,
		Setting.slider("level", "FOV multiplier", 0.05, 0.6, 0.25),
		Setting.bool("smooth", "Smooth zoom", true),
		Setting.bool("scroll", "Scroll to zoom", true));

	public static final Module FREELOOK = new Module("freelook", "Freelook",
		"Look around without turning", F, true,
		Setting.slider("sens", "Sensitivity", 0.3, 2.0, 1.0),
		Setting.bool("invert", "Invert pitch", false));

	public static final Module FULLBRIGHT = new Module("fullbright", "Fullbright",
		"Maximum brightness everywhere", F, false);

	public static final Module NAMETAG = new Module("nametag", "Nametag",
		"Glass nametags over players", F, false,
		Setting.bool("border", "Border", true),
		Setting.slider("distance", "Max distance", 8, 64, 32),
		Setting.bool("health", "Show health", false));

	public static final Module AUTO_RECONNECT = new Module("auto_reconnect", "Auto Reconnect",
		"Rejoin the server after a disconnect", F, false,
		Setting.slider("delay", "Delay (s)", 1, 30, 5),
		Setting.slider("attempts", "Max attempts", 1, 20, 5));

	public static final Module LEAVE_CHECK = new Module("leave_check", "Leave Check",
		"Asks before you leave a game", F, false,
		Setting.bool("singleplayer", "Also ask in singleplayer", false));

	// ---------- Rendering ----------
	public static final Module ENTITY_CULLING = new Module("entity_culling", "Entity Culling",
		"Hide entities you can't see", R, true,
		Setting.slider("distance", "Max distance", 16, 128, 64),
		Setting.bool("occlusion", "Hide behind blocks", true));

	public static final Module ADV_BLOCK_CULLING = new Module("adv_block_culling", "Adv. Block Culling",
		"Hide far or enclosed chests/signs", R, false,
		Setting.slider("distance", "Max distance", 16, 128, 64),
		Setting.bool("enclosed", "Cull enclosed blocks", true));

	public static final Module OCCLUSION_CULLING = new Module("occlusion_culling", "Occlusion Culling",
		"Hide chests/signs behind walls", R, false,
		Setting.slider("interval", "Check interval (ticks)", 1, 10, 3));

	public static final Module ANTI_ALIASING = new Module("anti_aliasing", "Anti-Aliasing",
		"Smooths jagged edges (FXAA)", R, false);

	public static final Module MOTION_BLUR = new Module("motion_blur", "Motion Blur",
		"Smooth blur while moving", R, false,
		Setting.slider("strength", "Strength", 1, 10, 5));

	public static final Module ITEM_PHYSICS = new Module("item_physics", "Item Physics",
		"Dropped items lie on the ground", R, false,
		Setting.bool("tumble", "Tumble in the air", true));

	public static final Module SKIN_3D = new Module("skin_3d", "3D Skins",
		"Real 3D hat, jacket, sleeves, pants", R, false,
		Setting.slider("depth", "Layer thickness", 0.1, 1.0, 0.3),
		Setting.bool("hat", "3D hat layer", true));

	public static final Module BLOCK_OUTLINE = new Module("block_outline", "Block Outline",
		"Custom colour for the block outline", R, false,
		Setting.slider("red", "Red", 0, 255, 139),
		Setting.slider("green", "Green", 0, 255, 92),
		Setting.slider("blue", "Blue", 0, 255, 246),
		Setting.slider("opacity", "Opacity", 0.1, 1.0, 1.0),
		Setting.bool("rainbow", "Rainbow", false));

	// ---------- Performance ----------
	public static final Module FRAME_GEN = new Module("frame_gen", "Frame Gen",
		"Auto FPS boost (phone & PC)", P, false,
		Setting.slider("target", "Target FPS", 30, 240, 60),
		Setting.slider("strength", "Boost strength", 1, 5, 3),
		Setting.bool("auto", "Auto-detect device", true));

	public static final Module DYNAMIC_RENDER = new Module("dynamic_render", "Dynamic Render Dist",
		"Adjusts distance to hold FPS", P, false,
		Setting.slider("target", "Target FPS", 30, 240, 60),
		Setting.slider("min", "Min distance", 4, 16, 6),
		Setting.slider("max", "Max distance", 8, 32, 16));

	public static final Module PARTICLES = new Module("smart_particles", "Smart Particles",
		"Fewer particles when FPS drops", P, false,
		Setting.slider("target", "Target FPS", 30, 240, 60));

	public static final Module FPS_STABILIZER = new Module("fps_stabilizer", "FPS Stabilizer",
		"Caps FPS for steady frame times", P, false,
		Setting.slider("cap", "FPS cap", 30, 260, 120));

	public static final Module VSYNC = new Module("smart_vsync", "Smart VSync",
		"VSync on only when it helps", P, false,
		Setting.slider("refresh", "Refresh rate (Hz)", 30, 360, 60));

	public static final Module POWER_SAVER = new Module("power_saver", "Power Saver",
		"Lower FPS cap in menus and background", P, false,
		Setting.slider("cap", "FPS cap", 20, 120, 60),
		Setting.bool("bg", "Throttle in background", true),
		Setting.bool("menus", "Throttle in menus", true));

	public static final Module PARTICLE_LIMIT = new Module("particle_limit", "Particle Limiter",
		"Caps how many particles are alive", P, false,
		Setting.slider("cap", "Max particles", 100, 4000, 1500),
		Setting.bool("distance_on", "Particle distance culling", false),
		Setting.slider("distance", "Particle distance", 8, 64, 32));

	public static final Module MEMORY_CLEANUP = new Module("memory_cleanup", "Memory Cleanup",
		"Frees RAM while you are in a menu", P, false,
		Setting.slider("threshold", "Cleanup threshold (%)", 60, 95, 80));

	// ---------- HUD ----------
	public static final Module HUD_FPS = new Module("hud_fps", "FPS Counter",
		"Shows your frames per second", H, true);

	public static final Module HUD_CPS = new Module("hud_cps", "CPS Counter",
		"Clicks per second", H, false,
		Setting.bool("right", "Show right click", true));

	public static final Module HUD_KEYS = new Module("hud_keystrokes", "Keystrokes HUD",
		"Shows WASD and mouse keys", H, false,
		Setting.bool("mouse", "Show mouse buttons", true),
		Setting.bool("space", "Show space bar", true),
		Setting.bool("cps", "Show CPS on mouse", true));

	public static final Module HUD_ARMOR = new Module("hud_armor", "Armor Status HUD",
		"Armor and durability", H, false,
		Setting.bool("percent", "Show percentage", true));

	public static final Module HUD_POTIONS = new Module("hud_potions", "Potion Effects HUD",
		"Active effects and timers", H, false);

	public static final Module HUD_COORDS = new Module("hud_coords", "Coordinates HUD",
		"Your XYZ position", H, false,
		Setting.bool("decimals", "Show decimals", false));

	public static final Module HUD_DIRECTION = new Module("hud_direction", "Direction HUD",
		"Compass direction you face", H, false);

	public static final Module HUD_PING = new Module("hud_ping", "Ping Display",
		"Server latency", H, false);

	public static final Module HUD_SPEED = new Module("hud_speed", "Speed Display",
		"Your movement speed", H, false,
		Setting.bool("kmh", "Use km/h", false));

	public static final Module HUD_REACH = new Module("hud_reach", "Reach Display",
		"Distance of your last hit", H, false);

	public static final Module HUD_COMBO = new Module("hud_combo", "Combo Counter",
		"Hits in a row", H, false,
		Setting.slider("timeout", "Reset after (s)", 1, 10, 3));

	public static final Module HUD_TARGET = new Module("hud_target", "Target HUD",
		"Health of the mob you look at", H, false,
		Setting.slider("hold", "Hold time (s)", 0.5, 5, 2));

	public static final Module HUD_INVENTORY = new Module("hud_inventory", "Inventory HUD",
		"Your inventory on screen", H, false);

	public static final Module HUD_CLOCK = new Module("hud_clock", "Clock HUD",
		"Real-world time", H, false,
		Setting.bool("h24", "24-hour clock", true),
		Setting.bool("seconds", "Show seconds", false));

	public static final Module HUD_TPS = new Module("hud_tps", "TPS Counter",
		"Server ticks per second", H, false);

	public static final Module HUD_MEMORY = new Module("hud_memory", "Memory Usage HUD",
		"Game RAM usage", H, false);

	// ---------- Menu preferences (not shown in the mod grid) ----------
	public static final Module VIDEO_EXTRA = new Module("video_extra", "Video extras",
		"Extra video switches", Module.HIDDEN, true,
		Setting.bool("no_particles", "Disable all particles", false),
		Setting.bool("no_weather", "Disable rain and snow", false));

	public static final Module PREFERENCES = new Module("preferences", "Preferences",
		"Menu options", Module.HIDDEN, true,
		Setting.bool("anim", "Menu animation", true),
		Setting.bool("title", "Glass title screen", true),
		Setting.bool("font", "Outfit font in menus", true),
		Setting.bool("pausebtn", "Glass button in menus", true),
		Setting.slider("dim", "Background dim", 0, 0.8, 0.3),
		Setting.slider("opacity", "Window opacity", 0.3, 1.0, 0.6));

	public static final List<Module> ALL = Collections.unmodifiableList(Arrays.asList(
		SPRINT, ZOOM, FREELOOK, FULLBRIGHT, NAMETAG, AUTO_RECONNECT, LEAVE_CHECK,
		ENTITY_CULLING, ADV_BLOCK_CULLING, OCCLUSION_CULLING, ANTI_ALIASING, MOTION_BLUR,
		ITEM_PHYSICS, SKIN_3D, BLOCK_OUTLINE,
		FRAME_GEN, DYNAMIC_RENDER, PARTICLES, FPS_STABILIZER, VSYNC, POWER_SAVER, PARTICLE_LIMIT, MEMORY_CLEANUP,
		HUD_FPS, HUD_CPS, HUD_KEYS, HUD_ARMOR, HUD_POTIONS, HUD_COORDS, HUD_DIRECTION, HUD_PING,
		HUD_SPEED, HUD_REACH, HUD_COMBO, HUD_TARGET, HUD_INVENTORY, HUD_CLOCK, HUD_TPS, HUD_MEMORY,
		VIDEO_EXTRA, PREFERENCES));

	private ModuleManager() {}
}
