package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.lwjgl.input.Mouse;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class Hud {
	public static boolean editing;

	public interface Drawer { void draw(Minecraft mc, int x, int y); }

	public static final class Block {
		public final String id, name;
		public int x, y, w, h;
		final Drawer drawer;
		Block(String id, String name, int w, int h, Drawer drawer) { this.id = id; this.name = name; this.w = w; this.h = h; this.drawer = drawer; }
		public void draw(Minecraft mc) { drawer.draw(mc, x, y); }
	}

	private static final int BG = 0x90101018;
	private static final String[] DIRS = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };

	// state
	private static final ArrayDeque<Long> LEFT = new ArrayDeque<Long>(), RIGHT = new ArrayDeque<Long>();
	private static boolean ld, rd;
	private static int combo, lastHurt;
	private static long lastHit;
	private static double reach = -1;
	private static EntityLivingBase target;
	private static long targetSeen;
	private static final float[] KEY_ANIM = new float[7];
	private static long lastNs;
	private static double speed;
	private static double lastX, lastZ;
	private static final SimpleDateFormat F24 = new SimpleDateFormat("HH:mm", Locale.ROOT), F24S = new SimpleDateFormat("HH:mm:ss", Locale.ROOT),
		F12 = new SimpleDateFormat("h:mm a", Locale.ROOT), F12S = new SimpleDateFormat("h:mm:ss a", Locale.ROOT);

	private Hud() {}

	// ------------------------------------------------------------ state updates

	/** Per frame: click detection. */
	public static void poll(Minecraft mc) {
		boolean l = mc.currentScreen == null && Mouse.isButtonDown(0);
		boolean r = mc.currentScreen == null && Mouse.isButtonDown(1);
		long now = System.currentTimeMillis();
		if (l && !ld) LEFT.addLast(now);
		if (r && !rd) RIGHT.addLast(now);
		ld = l; rd = r;
		while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
		while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();
	}

	/** Per tick. */
	public static void tick(Minecraft mc) {
		if (mc.thePlayer == null) { combo = 0; speed = 0; return; }
		double dx = mc.thePlayer.posX - lastX, dz = mc.thePlayer.posZ - lastZ;
		lastX = mc.thePlayer.posX; lastZ = mc.thePlayer.posZ;
		double s = Math.sqrt(dx * dx + dz * dz) * 20;
		speed = speed + (s - speed) * 0.3;

		if (mc.thePlayer.hurtTime > 0 && lastHurt == 0) combo = 0;
		lastHurt = mc.thePlayer.hurtTime;
		if (combo > 0 && System.currentTimeMillis() - lastHit > ModuleManager.HUD_COMBO.get("timeout").asNum() * 1000) combo = 0;

		MovingObjectPosition mop = mc.objectMouseOver;
		if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.entityHit instanceof EntityLivingBase) {
			target = (EntityLivingBase) mop.entityHit;
			targetSeen = System.currentTimeMillis();
		}
	}

	public static void onAttack(Minecraft mc, Entity victim) {
		combo++;
		lastHit = System.currentTimeMillis();
		MovingObjectPosition mop = mc.objectMouseOver;
		if (mop != null && mop.hitVec != null && mc.thePlayer != null) {
			Vec3 eye = mc.thePlayer.getPositionEyes(1f);
			reach = eye.distanceTo(mop.hitVec);
		} else if (mc.thePlayer != null) reach = mc.thePlayer.getDistanceToEntity(victim);
		if (victim instanceof EntityLivingBase) { target = (EntityLivingBase) victim; targetSeen = lastHit; }
	}

	// ------------------------------------------------------------ layout

	private static Block chip(String id, String name, String label, String value, int[] cursorY, int sw, int sh) {
		int w = 10 + Gfx.width(label) + 6 + Gfx.width(value) + 8;
		int dy = cursorY[0];
		cursorY[0] += 19;
		Block b = new Block(id, name, w, 16, (mc, x, y) -> {
			Gfx.round(x, y, w, 16, 4, BG);
			Gfx.text(label, x + 8, y + 4, Theme.LABEL);
			Gfx.shadow(value, x + 8 + Gfx.width(label) + 6, y + 4, 0xFFFFFFFF);
		});
		b.x = HudLayout.x(id, sw, 6);
		b.y = HudLayout.y(id, sh, dy);
		return b;
	}

	private static Block place(Block b, int sw, int sh, int defX, int defY) {
		b.x = HudLayout.x(b.id, sw, defX);
		b.y = HudLayout.y(b.id, sh, defY);
		return b;
	}

	/** Builds every enabled HUD block at its current position. */
	public static List<Block> layout(Minecraft mc, ScaledResolution sr) {
		List<Block> out = new ArrayList<Block>();
		int sw = sr.getScaledWidth(), sh = sr.getScaledHeight();
		int[] cy = { 6 };
		FontRenderer fr = mc.fontRendererObj;

		if (ModuleManager.HUD_FPS.enabled) out.add(chip("hud_fps", "FPS", "FPS", String.valueOf(Performance.fps()), cy, sw, sh));
		if (ModuleManager.HUD_CPS.enabled) {
			String v = ModuleManager.HUD_CPS.get("right").asBool() ? LEFT.size() + " | " + RIGHT.size() : String.valueOf(LEFT.size());
			out.add(chip("hud_cps", "CPS", "CPS", v, cy, sw, sh));
		}
		if (ModuleManager.HUD_COORDS.enabled && mc.thePlayer != null) {
			boolean dec = ModuleManager.HUD_COORDS.get("decimals").asBool();
			String v = dec ? String.format(Locale.ROOT, "%.1f, %.1f, %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ)
				: (int) Math.floor(mc.thePlayer.posX) + ", " + (int) Math.floor(mc.thePlayer.posY) + ", " + (int) Math.floor(mc.thePlayer.posZ);
			out.add(chip("hud_coords", "Coordinates", "XYZ", v, cy, sw, sh));
		}
		if (ModuleManager.HUD_DIRECTION.enabled && mc.thePlayer != null) {
			float yaw = ((mc.thePlayer.rotationYaw % 360f) + 360f) % 360f;
			out.add(chip("hud_direction", "Direction", "DIR", DIRS[(int) Math.floor(yaw / 45f + 0.5f) & 7], cy, sw, sh));
		}
		if (ModuleManager.HUD_PING.enabled && mc.thePlayer != null && mc.getNetHandler() != null) {
			NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
			String v = info == null || mc.isIntegratedServerRunning() ? "--" : info.getResponseTime() + " ms";
			out.add(chip("hud_ping", "Ping", "PING", v, cy, sw, sh));
		}
		if (ModuleManager.HUD_SPEED.enabled) {
			boolean kmh = ModuleManager.HUD_SPEED.get("kmh").asBool();
			String v = kmh ? String.format(Locale.ROOT, "%.1f km/h", speed * 3.6) : String.format(Locale.ROOT, "%.1f m/s", speed);
			out.add(chip("hud_speed", "Speed", "SPD", v, cy, sw, sh));
		}
		if (ModuleManager.HUD_REACH.enabled) {
			out.add(chip("hud_reach", "Reach", "REACH", reach < 0 ? "--" : String.format(Locale.ROOT, "%.2f", reach), cy, sw, sh));
		}
		if (ModuleManager.HUD_COMBO.enabled) out.add(chip("hud_combo", "Combo", "COMBO", String.valueOf(combo), cy, sw, sh));
		if (ModuleManager.HUD_CLOCK.enabled) {
			Module m = ModuleManager.HUD_CLOCK;
			boolean h24 = m.get("h24").asBool(), s = m.get("seconds").asBool();
			SimpleDateFormat f = h24 ? (s ? F24S : F24) : (s ? F12S : F12);
			out.add(chip("hud_clock", "Clock", "TIME", f.format(new Date()), cy, sw, sh));
		}
		if (ModuleManager.HUD_TPS.enabled) {
			double t = Tps.value();
			out.add(chip("hud_tps", "TPS", "TPS", t < 0 ? "--" : String.format(Locale.ROOT, "%.1f", t), cy, sw, sh));
		}
		if (ModuleManager.HUD_MEMORY.enabled) {
			Runtime rt = Runtime.getRuntime();
			long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
			out.add(chip("hud_memory", "Memory", "MEM", used + "/" + max + " MB", cy, sw, sh));
		}

		if (ModuleManager.HUD_KEYS.enabled) out.add(place(keystrokes(), sw, sh, 6, Math.max(6, sh / 2 - 30)));
		if (ModuleManager.HUD_ARMOR.enabled && mc.thePlayer != null) out.add(place(armor(), sw, sh, sw - 70, sh / 2 - 36));
		if (ModuleManager.HUD_POTIONS.enabled && mc.thePlayer != null) {
			Block b = potions(mc);
			if (b != null) out.add(place(b, sw, sh, sw - b.w - 6, 6));
		}
		if (ModuleManager.HUD_TARGET.enabled) {
			boolean show = target != null && target.isEntityAlive()
				&& System.currentTimeMillis() - targetSeen < ModuleManager.HUD_TARGET.get("hold").asNum() * 1000;
			if (show || editing) out.add(place(targetBlock(), sw, sh, sw / 2 - 60, sh / 2 + 24));
		}
		if (ModuleManager.HUD_INVENTORY.enabled && mc.thePlayer != null) out.add(place(inventory(), sw, sh, sw / 2 - 83, sh - 100));
		return out;
	}

	// ------------------------------------------------------------ blocks

	private static Block keystrokes() {
		Module m = ModuleManager.HUD_KEYS;
		boolean mouse = m.get("mouse").asBool(), space = m.get("space").asBool(), cps = m.get("cps").asBool();
		int h = 40 + (space ? 21 : 0) + (mouse ? 21 : 0);
		return new Block("hud_keystrokes", "Keystrokes", 62, h, (mc, x, y) -> {
			long now = System.nanoTime();
			float dt = lastNs == 0 ? 0.016f : Math.min((now - lastNs) / 1e9f, 0.1f);
			lastNs = now;
			boolean[] down = {
				mc.gameSettings.keyBindForward.isKeyDown(), mc.gameSettings.keyBindLeft.isKeyDown(),
				mc.gameSettings.keyBindBack.isKeyDown(), mc.gameSettings.keyBindRight.isKeyDown(),
				mc.gameSettings.keyBindJump.isKeyDown(), mc.gameSettings.keyBindAttack.isKeyDown(), mc.gameSettings.keyBindUseItem.isKeyDown() };
			for (int i = 0; i < 7; i++) KEY_ANIM[i] += ((down[i] ? 1f : 0f) - KEY_ANIM[i]) * Math.min(1f, dt * 16f);

			key(x + 21, y, 20, 19, "W", KEY_ANIM[0]);
			key(x, y + 21, 20, 19, "A", KEY_ANIM[1]);
			key(x + 21, y + 21, 20, 19, "S", KEY_ANIM[2]);
			key(x + 42, y + 21, 20, 19, "D", KEY_ANIM[3]);
			int cy = y + 42;
			if (space) { key(x, cy, 62, 15, "SPACE", KEY_ANIM[4]); cy += 17; }
			if (mouse) {
				key(x, cy, 30, 19, cps ? "L " + LEFT.size() : "LMB", KEY_ANIM[5]);
				key(x + 32, cy, 30, 19, cps ? "R " + RIGHT.size() : "RMB", KEY_ANIM[6]);
			}
		});
	}

	private static void key(int x, int y, int w, int h, String label, float a) {
		int bg = Gfx.lerp(BG, Gfx.alpha(Theme.PURPLE, 0.75f), a);
		Gfx.round(x, y, w, h, 4, bg);
		Gfx.center(label, x + w / 2, y + (h - 8) / 2, Gfx.lerp(0xFFD0D0DC, 0xFFFFFFFF, a));
	}

	private static Block armor() {
		boolean pct = ModuleManager.HUD_ARMOR.get("percent").asBool();
		return new Block("hud_armor", "Armor", 66, 72, (mc, x, y) -> {
			for (int i = 0; i < 4; i++) {
				ItemStack s = mc.thePlayer.inventory.armorInventory[3 - i]; // helmet first
				int yy = y + i * 18;
				Gfx.round(x, yy, 66, 17, 4, BG);
				if (s == null) continue;
				RenderHelper.enableGUIStandardItemLighting();
				mc.getRenderItem().renderItemAndEffectIntoGUI(s, x + 1, yy + 1);
				RenderHelper.disableStandardItemLighting();
				GlStateManager.disableLighting();
				GlStateManager.disableDepth();
				if (s.isItemStackDamageable()) {
					int left = s.getMaxDamage() - s.getItemDamage();
					float f = left / (float) s.getMaxDamage();
					String t = pct ? Math.round(f * 100) + "%" : String.valueOf(left);
					int col = f > 0.5f ? 0xFF55FF55 : f > 0.2f ? 0xFFFFD84A : 0xFFFF5555;
					Gfx.shadow(t, x + 22, yy + 5, col);
				}
				GlStateManager.enableDepth();
			}
			Gfx.reset();
		});
	}

	private static Block potions(Minecraft mc) {
		List<String> lines = new ArrayList<String>();
		List<Integer> colors = new ArrayList<Integer>();
		for (Object o : mc.thePlayer.getActivePotionEffects()) {
			PotionEffect e = (PotionEffect) o;
			Potion p = Potion.potionTypes[e.getPotionID()];
			if (p == null) continue;
			String name = I18n.format(e.getEffectName()) + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
			lines.add(name + "  " + Potion.getDurationString(e));
			colors.add(p.isBadEffect() ? 0xFFFF7777 : 0xFFFFFFFF);
		}
		if (lines.isEmpty() && !editing) return null;
		if (lines.isEmpty()) { lines.add("Speed 2  0:30"); colors.add(0xFFFFFFFF); }
		int w = 0;
		for (String s : lines) w = Math.max(w, Gfx.width(s));
		final int fw = w + 14;
		final int fh = lines.size() * 14 + 2;
		return new Block("hud_potions", "Potions", fw, fh, (m, x, y) -> {
			for (int i = 0; i < lines.size(); i++) {
				Gfx.round(x, y + i * 14, fw, 13, 4, BG);
				Gfx.shadow(lines.get(i), x + 7, y + i * 14 + 3, colors.get(i));
			}
		});
	}

	private static Block targetBlock() {
		return new Block("hud_target", "Target", 120, 30, (mc, x, y) -> {
			EntityLivingBase t = target;
			String name = t == null ? "Target" : Gfx.trim(t.getName(), 104);
			float hp = t == null ? 20f : t.getHealth(), max = t == null ? 20f : Math.max(1f, t.getMaxHealth());
			float f = Math.max(0f, Math.min(1f, hp / max));
			Gfx.round(x, y, 120, 30, 5, BG);
			Gfx.shadow(name, x + 8, y + 5, 0xFFFFFFFF);
			Gfx.round(x + 8, y + 18, 104, 5, 2, 0x60FFFFFF);
			int col = f > 0.5f ? 0xFF55DD55 : f > 0.25f ? 0xFFFFC83A : 0xFFFF5555;
			Gfx.round(x + 8, y + 18, Math.max(2, Math.round(104 * f)), 5, 2, col);
		});
	}

	private static Block inventory() {
		return new Block("hud_inventory", "Inventory", 166, 60, (mc, x, y) -> {
			Gfx.round(x, y, 166, 60, 5, BG);
			RenderHelper.enableGUIStandardItemLighting();
			for (int i = 0; i < 27; i++) {
				ItemStack s = mc.thePlayer.inventory.mainInventory[9 + i];
				if (s == null) continue;
				int ix = x + 4 + (i % 9) * 18, iy = y + 4 + (i / 9) * 18;
				mc.getRenderItem().renderItemAndEffectIntoGUI(s, ix, iy);
				mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRendererObj, s, ix, iy, null);
			}
			RenderHelper.disableStandardItemLighting();
			GlStateManager.disableLighting();
			Gfx.reset();
		});
	}

	// ------------------------------------------------------------ render

	public static void render(Minecraft mc, ScaledResolution sr) {
		if (editing || mc.gameSettings.showDebugInfo) return;
		for (Block b : layout(mc, sr)) b.draw(mc);
		GlStateManager.enableAlpha();
		GlStateManager.disableLighting();
		Gfx.reset();
	}
}
