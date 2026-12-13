package net.wildfoxltds.gg;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/**
 * Server ticks per second. The server sends its world time about once a second. A change in
 * getTotalWorldTime() on the client means such a packet arrived, so ticks between two packets
 * divided by the real time between them is the TPS.
 */
public final class Tps {
	private static final ArrayDeque<long[]> SAMPLES = new ArrayDeque<long[]>(); // {nanoTime, gameTime}
	private static long lastSync, lastSeen = Long.MIN_VALUE;

	private Tps() {}

	public static void tick(Minecraft mc) {
		if (mc.theWorld == null) {
			if (!SAMPLES.isEmpty()) SAMPLES.clear();
			lastSeen = Long.MIN_VALUE;
			return;
		}
		long game = mc.theWorld.getTotalWorldTime();
		if (game == lastSeen) return;
		long now = System.nanoTime();
		if (!SAMPLES.isEmpty() && game < SAMPLES.peekLast()[1]) SAMPLES.clear(); // new world / server
		lastSeen = game;
		SAMPLES.addLast(new long[] { now, game });
		while (SAMPLES.size() > 6) SAMPLES.pollFirst();
		lastSync = now;
	}

	/** Current TPS (0 to 20), or -1 when there is not enough data yet. */
	public static double value() {
		if (SAMPLES.size() < 2 || System.nanoTime() - lastSync > 5000000000L) return -1;
		long[] a = SAMPLES.peekFirst(), b = SAMPLES.peekLast();
		double sec = (b[0] - a[0]) / 1e9;
		if (sec < 0.5) return -1;
		return Math.max(0.0, Math.min(20.0, (b[1] - a[1]) / sec));
	}
}
