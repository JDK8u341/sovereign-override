package com.sovereign.override.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sovereign.override.SovereignConstants;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.platform.Services;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Dual-loader (Fabric + Forge) JSON configuration.
 * Stored under config/sovereign_override/ for clean human editing and zero external config deps.
 */
public final class SovereignConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ServerPolicy serverPolicy = new ServerPolicy();
    private static ClientTheme clientTheme = new ClientTheme();

    private SovereignConfig() {}

    public static ServerPolicy server() {
        return serverPolicy;
    }

    public static ClientTheme client() {
        return clientTheme;
    }

    public static Path configRoot() {
        return Services.PLATFORM.getConfigDirectory().resolve(SovereignConstants.MOD_ID);
    }

    public static Path bgmDirectory() {
        return configRoot().resolve("bgm");
    }

    public static void loadAll() {
        try {
            Files.createDirectories(configRoot());
            Files.createDirectories(bgmDirectory());
        } catch (IOException e) {
            SovereignConstants.LOGGER.error("Failed to create Sovereign Override config directories", e);
        }
        serverPolicy = loadOrCreate(configRoot().resolve("server_policy.json"), ServerPolicy.class, new ServerPolicy());
        serverPolicy.ensureDefaults();
        clientTheme = loadOrCreate(configRoot().resolve("client_theme.json"), ClientTheme.class, new ClientTheme());
    }

    public static void saveServerPolicy() {
        save(configRoot().resolve("server_policy.json"), serverPolicy);
    }

    public static void saveClientTheme() {
        save(configRoot().resolve("client_theme.json"), clientTheme);
    }

    private static <T> T loadOrCreate(Path file, Class<T> type, T defaults) {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                T loaded = GSON.fromJson(reader, type);
                if (loaded != null) {
                    return loaded;
                }
            } catch (Exception e) {
                SovereignConstants.LOGGER.warn("Failed to parse {}, falling back to defaults: {}", file, e.getMessage());
            }
        }
        save(file, defaults);
        return defaults;
    }

    private static void save(Path file, Object data) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(data, writer);
            }
        } catch (IOException e) {
            SovereignConstants.LOGGER.error("Failed to save config file {}", file, e);
        }
    }

    public static final class ServerPolicy {
        public boolean allowAllOps = true;
        public boolean allowSingleplayerOwner = true;
        public int requiredOpLevel = 2;
        public Set<String> playerWhitelist = new LinkedHashSet<>();
        public Map<String, Boolean> enabledFeatures = new LinkedHashMap<>();
        public int defaultQuarantineSeconds = 300;
        public boolean protectPlayerContainersFromWrath = true;
        public Set<String> knownHostileNamespaces = new LinkedHashSet<>();
        public Set<String> friendlyNamespaces = new LinkedHashSet<>();

        public ServerPolicy() {
            ensureDefaults();
        }

        public void ensureDefaults() {
            if (enabledFeatures == null) {
                enabledFeatures = new LinkedHashMap<>();
            }
            for (SovereignFeature feature : SovereignFeature.values()) {
                enabledFeatures.putIfAbsent(feature.key(), true);
            }
            if (playerWhitelist == null) {
                playerWhitelist = new LinkedHashSet<>();
            }
            if (knownHostileNamespaces == null || knownHostileNamespaces.isEmpty()) {
                knownHostileNamespaces = new LinkedHashSet<>();
                // First-batch modpacks & notorious horror mod namespaces (verified against local PCL packs)
                knownHostileNamespaces.add("thebrokenscript");
                knownHostileNamespaces.add("spb-revamped");
                knownHostileNamespaces.add("horrormessages");
                knownHostileNamespaces.add("cave_dweller");
                knownHostileNamespaces.add("cavedweller");
                knownHostileNamespaces.add("man_from_the_fog");
                knownHostileNamespaces.add("fromthefog");
                knownHostileNamespaces.add("the_knocker");
                knownHostileNamespaces.add("the_anomaly");
                knownHostileNamespaces.add("backrooms");
                knownHostileNamespaces.add("found_footage");
                knownHostileNamespaces.add("backrooms_found_footage");
                knownHostileNamespaces.add("arphex");
                knownHostileNamespaces.add("weeping_angels");
                knownHostileNamespaces.add("born_in_chaos_v1");
                knownHostileNamespaces.add("undead_revamp2");
                knownHostileNamespaces.add("endofdays");
                knownHostileNamespaces.add("the_man");
                knownHostileNamespaces.add("sanitydim");
                knownHostileNamespaces.add("enhancedvisuals");
            }
            if (friendlyNamespaces == null) {
                friendlyNamespaces = new LinkedHashSet<>();
            }
        }

        public boolean isFeatureEnabled(SovereignFeature feature) {
            return enabledFeatures.getOrDefault(feature.key(), true);
        }
    }

    public static final class ClientTheme {
        public String themePreset = "DUAL_CYAN_CRIMSON";
        public boolean muteHorrorSoundsOnAscend = true;
        public boolean customBgmEnabled = true;
        public boolean showTelemetryToasts = true;
        public float hudScale = 1.0F;
    }
}
