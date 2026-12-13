package net.wildfoxltds.gg;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GlassConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Video settings as they were before a performance module changed them. */
	public static final Map<String, Double> ORIGINALS = new HashMap<String, Double>();

	private GlassConfig() {}

	private static File file() {
		File dir = new File(Minecraft.getMinecraft().mcDataDir, "config");
		if (!dir.exists()) dir.mkdirs();
		return new File(dir, "glass-client.json");
	}

	public static void load() {
		File f = file();
		if (!f.exists()) return;
		Reader r = null;
		try {
			r = new InputStreamReader(new FileInputStream(f), "UTF-8");
			JsonObject root = GSON.fromJson(r, JsonObject.class);
			if (root == null) return;
			for (Module m : ModuleManager.ALL) {
				if (!root.has(m.id)) continue;
				JsonObject o = root.getAsJsonObject(m.id);
				if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
				for (Setting s : m.settings) if (o.has(s.key)) s.set(o.get(s.key).getAsDouble());
			}
			if (root.has("_originals")) {
				for (Map.Entry<String, com.google.gson.JsonElement> e : root.getAsJsonObject("_originals").entrySet())
					ORIGINALS.put(e.getKey(), e.getValue().getAsDouble());
			}
			if (root.has("_layout")) {
				for (Map.Entry<String, com.google.gson.JsonElement> e : root.getAsJsonObject("_layout").entrySet()) {
					JsonArray a = e.getValue().getAsJsonArray();
					HudLayout.all().put(e.getKey(), new float[] { a.get(0).getAsFloat(), a.get(1).getAsFloat() });
				}
			}
			if (root.has("_theme")) Theme.set(root.get("_theme").getAsInt());
			if (root.has("_profiles")) {
				for (Map.Entry<String, com.google.gson.JsonElement> e : root.getAsJsonObject("_profiles").entrySet()) {
					Map<String, Double> m = new LinkedHashMap<String, Double>();
					for (Map.Entry<String, com.google.gson.JsonElement> v : e.getValue().getAsJsonObject().entrySet())
						m.put(v.getKey(), v.getValue().getAsDouble());
					Profiles.all().put(Integer.parseInt(e.getKey()), m);
				}
			}
		} catch (Exception e) {
			GlassClient.LOGGER.warn("Could not load config", e);
		} finally {
			try { if (r != null) r.close(); } catch (Exception ignored) {}
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		for (Module m : ModuleManager.ALL) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.enabled);
			for (Setting s : m.settings) o.addProperty(s.key, s.asNum());
			root.add(m.id, o);
		}

		JsonObject orig = new JsonObject();
		for (Map.Entry<String, Double> e : ORIGINALS.entrySet()) orig.addProperty(e.getKey(), e.getValue());
		root.add("_originals", orig);

		JsonObject layout = new JsonObject();
		for (Map.Entry<String, float[]> e : HudLayout.all().entrySet()) {
			JsonArray a = new JsonArray();
			a.add(new com.google.gson.JsonPrimitive(e.getValue()[0]));
			a.add(new com.google.gson.JsonPrimitive(e.getValue()[1]));
			layout.add(e.getKey(), a);
		}
		root.add("_layout", layout);

		root.addProperty("_theme", Theme.index);

		JsonObject profiles = new JsonObject();
		for (Map.Entry<Integer, Map<String, Double>> e : Profiles.all().entrySet()) {
			JsonObject po = new JsonObject();
			for (Map.Entry<String, Double> v : e.getValue().entrySet()) po.addProperty(v.getKey(), v.getValue());
			profiles.add(String.valueOf(e.getKey()), po);
		}
		root.add("_profiles", profiles);

		Writer w = null;
		try {
			w = new OutputStreamWriter(new FileOutputStream(file()), "UTF-8");
			GSON.toJson(root, w);
		} catch (Exception e) {
			GlassClient.LOGGER.warn("Could not save config", e);
		} finally {
			try { if (w != null) w.close(); } catch (Exception ignored) {}
		}
	}
}
