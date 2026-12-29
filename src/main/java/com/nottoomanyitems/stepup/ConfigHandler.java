package com.nottoomanyitems.stepup;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public final class ConfigHandler {
    public static final String DEFAULT_KEY = "mod.stepup.config.default";
    public static final String[] STEPUP_KEYS = {
        "mod.stepup.config.dostepup",
        "mod.stepup.config.nostepup",
        "mod.stepup.config.vanillajump"
    };

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path configPath;
    private static int defaultMode = 0;
    private static final Map<String, Integer> serverModes = new TreeMap<>();
    private static boolean dirty = false;

    private ConfigHandler() {
    }

    public static void load(Path path) {
        configPath = path;
        defaultMode = 0;
        serverModes.clear();
        dirty = false;

        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root != null && root.isJsonObject()) {
                    parseConfigObject(root.getAsJsonObject());
                }
            } catch (IOException | JsonSyntaxException ex) {
                Main.LOGGER.error("Failed to read config file {}, using defaults", path, ex);
            }
        } else {
            dirty = true;
        }

        if (dirty) {
            save();
        }
    }

    private static void parseConfigObject(JsonObject root) {
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String key = entry.getKey();
            Integer value = extractModeValue(entry.getValue());
            if (value == null) {
                continue;
            }
            int clamped = normalizeMode(value);
            if (clamped != value || entry.getValue().isJsonObject()) {
                // Migrate legacy GBfabrictools object entries or invalid values
                dirty = true;
            }
            if (DEFAULT_KEY.equals(key)) {
                defaultMode = clamped;
            } else {
                serverModes.put(key, clamped);
            }
        }
    }

    private static Integer extractModeValue(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsInt();
        }
        if (element.isJsonObject()) {
            JsonElement nested = element.getAsJsonObject().get("value");
            if (nested != null && nested.isJsonPrimitive() && nested.getAsJsonPrimitive().isNumber()) {
                return nested.getAsInt();
            }
        }
        return null;
    }

    private static int normalizeMode(int mode) {
        if (mode < 0 || mode >= STEPUP_KEYS.length) {
            return 0;
        }
        return mode;
    }

    public static void save() {
        if (configPath == null) {
            return;
        }
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Map<String, Integer> output = new LinkedHashMap<>();
            output.put(DEFAULT_KEY, defaultMode);
            output.putAll(serverModes);
            try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(output, writer);
            }
            dirty = false;
        } catch (IOException ex) {
            Main.LOGGER.error("Failed to save config file {}", configPath, ex);
        }
    }

    public static void reloadConfig() {
        if (dirty) {
            save();
        }
    }

    public static void loadConfigForServer(String serverName) {
        if (serverName == null) {
            StepChanger.autoJumpState = defaultMode;
            return;
        }
        Integer saved = serverModes.get(serverName);
        if (saved == null) {
            saved = defaultMode;
            serverModes.put(serverName, saved);
            dirty = true;
        }
        StepChanger.autoJumpState = saved;
        Main.LOGGER.info("Setting StepUp state on {} to {}", serverName, StepChanger.autoJumpState);
        reloadConfig();
    }

    public static int getDefaultConfigValue() {
        return defaultMode;
    }

    public static void setDefaultConfigValue(int mode) {
        int normalized = normalizeMode(mode);
        if (defaultMode != normalized) {
            defaultMode = normalized;
            dirty = true;
        }
    }

    public static Map<String, Integer> getServerModes() {
        return Collections.unmodifiableMap(serverModes);
    }

    public static void setServerMode(String serverName, int mode) {
        if (serverName == null) {
            return;
        }
        int normalized = normalizeMode(mode);
        Integer previous = serverModes.put(serverName, normalized);
        if (previous == null || previous != normalized) {
            dirty = true;
        }
        if (serverName.equals(StepChanger.serverName)) {
            StepChanger.autoJumpState = normalized;
        }
    }

    public static void changeConfig() {
        if (StepChanger.serverName != null) {
            setServerMode(StepChanger.serverName, StepChanger.autoJumpState);
            reloadConfig();
        }
    }
}
