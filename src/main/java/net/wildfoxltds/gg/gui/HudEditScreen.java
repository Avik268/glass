package net.wildfoxltds.gg.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.wildfoxltds.gg.GlassConfig;
import net.wildfoxltds.gg.Gfx;
import net.wildfoxltds.gg.Hud;
import net.wildfoxltds.gg.HudLayout;
import net.wildfoxltds.gg.Theme;

import java.io.IOException;
import java.util.List;

/** Drag the HUD blocks where you want them. */
public class HudEditScreen extends GuiScreen {
	private final GuiScreen parent;
	private Hud.Block dragging;
	private int offX, offY;

	public HudEditScreen(GuiScreen parent) { this.parent = parent; }

	@Override
	public void initGui() {
		Hud.editing = true;
		buttonList.clear();
		buttonList.add(new GuiButton(1, width / 2 - 102, height - 28, 100, 20, "Done"));
		buttonList.add(new GuiButton(2, width / 2 + 2, height - 28, 100, 20, "Reset positions"));
	}

	@Override
	protected void actionPerformed(GuiButton b) throws IOException {
		if (b.id == 1) mc.displayGuiScreen(parent);
		if (b.id == 2) HudLayout.clear();
	}

	@Override
	public void drawScreen(int mx, int my, float pt) {
		drawRect(0, 0, width, height, 0x80000000);
		ScaledResolution sr = new ScaledResolution(mc);
		List<Hud.Block> blocks = Hud.layout(mc, sr);
		for (Hud.Block b : blocks) {
			b.draw(mc);
			boolean hover = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
			Gfx.outline(b.x - 2, b.y - 2, b.w + 4, b.h + 4, 4, hover || b == dragging ? Theme.PURPLE : 0x80FFFFFF);
		}
		Gfx.center("Drag blocks to move them", width / 2, 12, 0xFFFFFFFF);
		if (blocks.isEmpty()) Gfx.center("Turn on a HUD mod in the Glass menu first.", width / 2, 26, 0xFFB0B0C0);
		super.drawScreen(mx, my, pt);
	}

	@Override
	protected void mouseClicked(int mx, int my, int btn) throws IOException {
		super.mouseClicked(mx, my, btn);
		if (btn != 0) return;
		List<Hud.Block> blocks = Hud.layout(mc, new ScaledResolution(mc));
		for (int i = blocks.size() - 1; i >= 0; i--) {
			Hud.Block b = blocks.get(i);
			if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
				dragging = b;
				offX = mx - b.x;
				offY = my - b.y;
				return;
			}
		}
	}

	@Override
	protected void mouseClickMove(int mx, int my, int btn, long time) {
		if (dragging == null) return;
		int nx = Math.max(0, Math.min(width - dragging.w, mx - offX));
		int ny = Math.max(0, Math.min(height - dragging.h, my - offY));
		HudLayout.set(dragging.id, nx, ny, width, height);
		dragging.x = nx;
		dragging.y = ny;
	}

	@Override
	protected void mouseReleased(int mx, int my, int state) {
		super.mouseReleased(mx, my, state);
		if (dragging != null) { dragging = null; GlassConfig.save(); }
	}

	@Override
	public void onGuiClosed() {
		Hud.editing = false;
		GlassConfig.save();
	}

	@Override
	public boolean doesGuiPauseGame() { return false; }
}
