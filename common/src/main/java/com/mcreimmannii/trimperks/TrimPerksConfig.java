package com.mcreimmannii.trimperks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple JSON config shared by all loaders. Each loader points {@link #setConfigDir(Path)} at its
 * config directory and calls {@link #load()} during mod init, which reads (or creates)
 * {@code config/trimperks.json}.
 *
 * <pre>
 * {
 *   "enabled": true,
 *   "globalMultiplier": 1.0,
 *   "materialMultipliers": {
 *     "iron": 1.0,
 *     "diamond": 1.0
 *   }
 * }
 * </pre>
 *
 * The final amount for an effect is {@code effect.amount * globalMultiplier * materialMultipliers[material]}.
 * Set {@code enabled} to {@code false} to disable all trim perks without uninstalling the mod.
 */
public final class TrimPerksConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = Constants.MOD_ID + ".json";

    private static Path configDir;
    private static volatile boolean enabled = true;
    private static volatile double globalMultiplier = 1.0;
    /** Per-material multiplier keyed by the short material name, e.g. "iron" or "resin". */
    private static volatile Map<String, Double> materialMultipliers = defaultMaterialMultipliers();

    private TrimPerksConfig() {
    }

    /** Called once by each loader with its config directory. */
    public static void setConfigDir(Path dir) {
        configDir = dir;
    }

    /** Reads the config file, filling in any missing keys, and writes the resolved file back out. */
    public static void load() {
        if (configDir == null) {
            Constants.LOG.warn("Config directory was not set; using default trim perk values.");
            return;
        }

        Path file = configDir.resolve(FILE_NAME);
        JsonObject root = new JsonObject();

        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed != null && parsed.isJsonObject()) {
                    root = parsed.getAsJsonObject();
                } else {
                    Constants.LOG.warn("{} is not a JSON object; using defaults.", file);
                }
            } catch (Exception e) {
                Constants.LOG.warn("Could not read {}, using defaults.", file, e);
            }
        }

        boolean resolvedEnabled = readBoolean(root, "enabled", true);
        double resolvedGlobal = sanitize(readDouble(root, "globalMultiplier", 1.0));

        Map<String, Double> defaults = defaultMaterialMultipliers();
        Map<String, Double> resolvedMaterials = new LinkedHashMap<>(defaults);
        JsonObject materialsJson = root.has("materialMultipliers") && root.get("materialMultipliers").isJsonObject()
                ? root.getAsJsonObject("materialMultipliers")
                : new JsonObject();
        for (String name : defaults.keySet()) {
            resolvedMaterials.put(name, sanitize(readDouble(materialsJson, name, defaults.get(name))));
        }

        enabled = resolvedEnabled;
        globalMultiplier = resolvedGlobal;
        materialMultipliers = resolvedMaterials;

        write(file, resolvedEnabled, resolvedGlobal, resolvedMaterials);
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** Combined global and per-material multiplier for the given material name. */
    public static double multiplierFor(String materialName) {
        return globalMultiplier * materialMultipliers.getOrDefault(materialName, 1.0);
    }

    private static Map<String, Double> defaultMaterialMultipliers() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (PerkTable.MaterialPerks perks : PerkTable.MATERIALS) {
            map.put(perks.name(), 1.0);
        }
        return map;
    }

    private static void write(Path file, boolean enabled, double global, Map<String, Double> materials) {
        JsonObject out = new JsonObject();
        out.addProperty("enabled", enabled);
        out.addProperty("globalMultiplier", global);

        JsonObject materialJson = new JsonObject();
        for (Map.Entry<String, Double> entry : materials.entrySet()) {
            materialJson.addProperty(entry.getKey(), entry.getValue());
        }
        out.add("materialMultipliers", materialJson);

        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(out, writer);
            }
        } catch (IOException e) {
            Constants.LOG.warn("Could not write {}", file, e);
        }
    }

    private static boolean readBoolean(JsonObject object, String key, boolean fallback) {
        try {
            return object.has(key) ? object.get(key).getAsBoolean() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static double readDouble(JsonObject object, String key, double fallback) {
        try {
            return object.has(key) ? object.get(key).getAsDouble() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static double sanitize(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            return 1.0;
        }
        return value;
    }
}
