package net.wildfoxltds.gg;

/** Icon indices in the icon sheets (9 columns x 6 rows, row by row). */
public final class Icons {
	private Icons() {}

	public static final int SPRINT = 0, ZOOM = 1, EYE = 2, SUN = 3, TAG = 4, FRAME = 5, CUBE = 6, OVERLAP = 7, SPARKLE = 8, BLUR = 9,
		GRID4 = 10, FILM = 11, MOUNTAIN = 12, CHIP = 13, SPARKLES = 14, GAUGE = 15, MONITOR = 16, BARS = 17, BARCHART = 18,
		MOUSE = 19, KEYBOARD = 20, SHIELD = 21, FLASK = 22, PIN = 23, COMPASS = 24, WIFI = 25, STOPWATCH = 26, RULER = 27,
		BOLT = 28, CROSS = 29, GRID9 = 30, CLOCK = 31, RAM = 32, LAYOUT = 33, SEARCH = 34, SLIDERS = 35, USER = 36,
		PALETTE = 37, GEAR = 38, HISTORY = 39, CHAT = 40, STAR5 = 41, LEFT = 42, RIGHT = 43, CLOSE = 44, VULKAN = 45,
		DIAMOND = 46, GLOBE = 47, RECONNECT = 48, LEAVE = 49, ITEM_DROP = 50, SKIN = 51, OUTLINE = 52, PULSE = 53;

	public static final int[] ICON_SIZES = { 20, 24, 28, 32, 40, 48, 56, 64, 80, 96, 112, 128 };
	public static final int[] LOGO_SIZES = { 48, 64, 80, 96, 112, 128, 160, 192, 224, 256 };

	public static int forModule(String id) {
		if (id.equals("toggle_sprint")) return SPRINT;
		if (id.equals("zoom")) return ZOOM;
		if (id.equals("freelook")) return EYE;
		if (id.equals("fullbright")) return SUN;
		if (id.equals("nametag")) return TAG;
		if (id.equals("entity_culling")) return FRAME;
		if (id.equals("adv_block_culling")) return CUBE;
		if (id.equals("occlusion_culling")) return OVERLAP;
		if (id.equals("anti_aliasing")) return SPARKLE;
		if (id.equals("motion_blur")) return BLUR;
		if (id.equals("frame_gen")) return FILM;
		if (id.equals("dynamic_render")) return MOUNTAIN;
		if (id.equals("smart_particles")) return SPARKLES;
		if (id.equals("particle_limit")) return GRID4;
		if (id.equals("fps_stabilizer")) return GAUGE;
		if (id.equals("smart_vsync")) return MONITOR;
		if (id.equals("power_saver")) return BOLT;
		if (id.equals("memory_cleanup")) return RAM;
		if (id.equals("auto_reconnect")) return RECONNECT;
		if (id.equals("leave_check")) return LEAVE;
		if (id.equals("item_physics")) return ITEM_DROP;
		if (id.equals("skin_3d")) return SKIN;
		if (id.equals("block_outline")) return OUTLINE;
		if (id.equals("hud_tps")) return PULSE;
		if (id.equals("hud_fps")) return BARCHART;
		if (id.equals("hud_cps")) return MOUSE;
		if (id.equals("hud_keystrokes")) return KEYBOARD;
		if (id.equals("hud_armor")) return SHIELD;
		if (id.equals("hud_potions")) return FLASK;
		if (id.equals("hud_coords")) return PIN;
		if (id.equals("hud_direction")) return COMPASS;
		if (id.equals("hud_ping")) return WIFI;
		if (id.equals("hud_speed")) return STOPWATCH;
		if (id.equals("hud_reach")) return RULER;
		if (id.equals("hud_combo")) return BOLT;
		if (id.equals("hud_target")) return CROSS;
		if (id.equals("hud_inventory")) return GRID9;
		if (id.equals("hud_clock")) return CLOCK;
		if (id.equals("hud_memory")) return RAM;
		return SLIDERS;
	}
}
