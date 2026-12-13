package net.wildfoxltds.gg.gui;

import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraftforge.fml.client.GuiModList;
import net.wildfoxltds.gg.Gfx;
import net.wildfoxltds.gg.OutfitFont;
import net.wildfoxltds.gg.Theme;

import java.io.IOException;

/** Replacement for the vanilla title screen: animated glass background and glass buttons. */
public class GlassTitleScreen extends GuiScreen {
	private static final String[] LABELS = { "Singleplayer", "Multiplayer", "Mods", "Options", "Glass menu", "Quit game" };
	private final long start = System.currentTimeMillis();

	@Override
	public boolean doesGuiPauseGame() { return false; }

	@Override
	public void drawScreen(int mx, int my, float pt) {
		Gfx.outfit = true;
		try {
			float t = (System.currentTimeMillis() - start) / 1000f;

			// background
			Gfx.roundGradient(0, 0, width, height, 0, 0xFF090912, 0xFF1A1030);
			for (int i = 0; i < 5; i++) {
				float ph = t * (0.12f + i * 0.03f) + i * 1.7f;
				int r = 50 + i * 18;
				int cx = (int) (width * (0.5f + 0.42f * Math.sin(ph + i)));
				int cy = (int) (height * (0.5f + 0.38f * Math.cos(ph * 0.8f + i * 2)));
				int col = i % 2 == 0 ? Theme.PURPLE : Theme.LABEL;
				for (int k = 3; k >= 1; k--) Gfx.round(cx - r * k / 3, cy - r * k / 3, r * 2 * k / 3, r * 2 * k / 3, r * k / 3, Gfx.alpha(col, 0.05f));
			}

			// title
			int sf = new net.minecraft.client.gui.ScaledResolution(mc).getScaleFactor();
			int em = Math.round(26f * sf);
			float tw = OutfitFont.widthPx("GLASS", true, em);
			Gfx.logo(width / 2f - 20, Math.max(2, height / 2f - 158), 40, Theme.LABEL);
			OutfitFont.drawPx("GLASS", (width - tw) / 2f, height / 2f - 104, 0xFFFFFFFF, true, em);
			String sub = "CLIENT  FOR  1.8.9";
			Gfx.center(sub, width / 2, height / 2 - 76, Theme.LABEL);

			// buttons
			int bw = 150, bh = 20, gap = 4;
			int total = LABELS.length * (bh + gap) - gap;
			int bx = (width - bw) / 2, by = Math.max(height / 2 - 60, 10);
			if (by + total > height - 14) by = Math.max(4, height - 14 - total);
			for (int i = 0; i < LABELS.length; i++) {
				int y = by + i * (bh + gap);
				boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + bh;
				boolean accent = i == 4;
				int top = accent ? Gfx.alpha(Theme.PURPLE, hover ? 0.9f : 0.65f) : (hover ? 0x45FFFFFF : 0x28FFFFFF);
				Gfx.panel(bx, y, bw, bh, 6, top, accent ? Gfx.alpha(Theme.PURPLE, hover ? 0.7f : 0.45f) : 0x14FFFFFF, 0x30FFFFFF);
				Gfx.center(LABELS[i], width / 2, y + 6, 0xFFFFFFFF);
			}
			Gfx.text("Minecraft 1.8.9  |  Glass Client", 6, height - 12, 0xFF80809A);
			Gfx.reset();
		} finally {
			Gfx.outfit = false;
		}
	}

	@Override
	protected void mouseClicked(int mx, int my, int btn) throws IOException {
		super.mouseClicked(mx, my, btn);
		if (btn != 0) return;
		int bw = 150, bh = 20, gap = 4;
		int total = LABELS.length * (bh + gap) - gap;
		int bx = (width - bw) / 2, by = Math.max(height / 2 - 60, 10);
		if (by + total > height - 14) by = Math.max(4, height - 14 - total);
		for (int i = 0; i < LABELS.length; i++) {
			int y = by + i * (bh + gap);
			if (mx >= bx && mx < bx + bw && my >= y && my < y + bh) { click(i); return; }
		}
	}

	private void click(int i) {
		switch (i) {
			case 0: mc.displayGuiScreen(new GuiSelectWorld(this)); break;
			case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
			case 2: mc.displayGuiScreen(new GuiModList(this)); break;
			case 3: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
			case 4: mc.displayGuiScreen(new GlassScreen(this)); break;
			default: mc.shutdown(); break;
		}
	}

	@Override
	protected void keyTyped(char c, int key) throws IOException {
		if (key == net.wildfoxltds.gg.Keybinds.MENU.getKeyCode()) mc.displayGuiScreen(new GlassScreen(this));
		// Escape does nothing on the title screen
	}
}
