package com.libri.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.libri.network.ConfigSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path GLOBAL_PATH = FabricLoader.getInstance().getConfigDir().resolve("libri.json");

    private static ModConfig GLOBAL_INSTANCE = new ModConfig();
    private static @Nullable ModConfig WORLD_INSTANCE = null;
    private static @Nullable ModConfig REMOTE_INSTANCE = null;
    private static @Nullable MinecraftServer ACTIVE_SERVER = null;
    private static @Nullable Path WORLD_PATH = null;
    private static Runnable ON_CONFIG_CHANGED = () -> {};

    public static void setOnConfigChanged(Runnable listener) {
        ON_CONFIG_CHANGED = listener != null ? listener : () -> {};
    }

    private static void notifyChanged() {
        ON_CONFIG_CHANGED.run();
    }

    public boolean removeAnvilCap = true;
    public EnchantmentMaxLevelMode enchantmentMaxLevelMode = EnchantmentMaxLevelMode.VANILLA;
    public int enchantmentCustomMaxLevel = 10;
    public EnchantmentMaxLevelMode modEnchantmentMaxLevelMode = EnchantmentMaxLevelMode.VANILLA;
    public int modEnchantmentCustomMaxLevel = 5;
    public int resonanceMaxBlocks = 16;
    public static List<String> getDefaultSiftingJunkBlocks() {
        return new ArrayList<>(Arrays.asList(
                "minecraft:cobblestone",
                "minecraft:cobbled_deepslate",
                "minecraft:deepslate",
                "minecraft:diorite",
                "minecraft:andesite",
                "minecraft:granite",
                "minecraft:tuff",
                "minecraft:gravel"
        ));
    }

    public List<String> siftingJunkBlocks = getDefaultSiftingJunkBlocks();

    public int trophyMaxLevel = 1;
    public float trophyHeadBaseChance = 0.08f;
    public float trophyHeadLevelMultiplier = 0.0f;
    public int trophyEggMinLevel = 1;
    public float trophyEggChance = 0.02f;

    public enum EnchantmentMaxLevelMode {
        VANILLA,
        CUSTOM
    }

    public static ModConfig get() {
        if (REMOTE_INSTANCE != null) return REMOTE_INSTANCE;
        if (WORLD_INSTANCE != null) return WORLD_INSTANCE;
        return GLOBAL_INSTANCE;
    }

    public static boolean hasActiveLocalServer() {
        return ACTIVE_SERVER != null && WORLD_PATH != null;
    }

    public static boolean hasWorldOverride() {
        return WORLD_INSTANCE != null;
    }

    public static boolean isConnectedToRemoteServer() {
        return REMOTE_INSTANCE != null && ACTIVE_SERVER == null;
    }

    public static void load() {
        GLOBAL_INSTANCE = readFromPath(GLOBAL_PATH);
    }

    public static void onServerStarting(MinecraftServer server) {
        ACTIVE_SERVER = server;
        REMOTE_INSTANCE = null;
        WORLD_PATH = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve("libri.json");
        if (Files.exists(WORLD_PATH)) {
            WORLD_INSTANCE = readFromPath(WORLD_PATH);
        } else {
            WORLD_INSTANCE = null;
        }
        notifyChanged();
    }

    public static void onServerStopped() {
        ACTIVE_SERVER = null;
        WORLD_PATH = null;
        WORLD_INSTANCE = null;
        notifyChanged();
    }

    public static String toSyncJson() {
        return GSON.toJson(get());
    }

    public static void applyRemoteSync(String json) {
        if (ACTIVE_SERVER != null) return;
        REMOTE_INSTANCE = parseAndSanitize(json);
        notifyChanged();
    }

    public static void clearRemoteSync() {
        REMOTE_INSTANCE = null;
        notifyChanged();
    }

    public static ModConfig createEditableDraft() {
        if (ACTIVE_SERVER != null) {
            return copyOf(WORLD_INSTANCE != null ? WORLD_INSTANCE : GLOBAL_INSTANCE);
        }
        return copyOf(GLOBAL_INSTANCE);
    }

    public static void saveDraft(ModConfig draft, boolean forCurrentWorld) {
        ModConfig clean = copyOf(draft);
        if (forCurrentWorld && ACTIVE_SERVER != null && WORLD_PATH != null) {
            WORLD_INSTANCE = clean;
            writeToPath(WORLD_PATH, clean);
            broadcastSync();
        } else {
            GLOBAL_INSTANCE = clean;
            writeToPath(GLOBAL_PATH, clean);
            if (ACTIVE_SERVER != null && WORLD_PATH != null) {
                WORLD_INSTANCE = null;
                try {
                    Files.deleteIfExists(WORLD_PATH);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                broadcastSync();
            }
        }
        notifyChanged();
    }

    public static void save() {
        saveDraft(get(), hasActiveLocalServer() && hasWorldOverride());
    }

    private static void broadcastSync() {
        if (ACTIVE_SERVER == null) return;
        String json = GSON.toJson(get());
        for (ServerPlayer player : ACTIVE_SERVER.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, new ConfigSyncPayload(json));
        }
    }

    private static ModConfig readFromPath(Path path) {
        try {
            if (Files.exists(path)) {
                return parseAndSanitize(Files.readString(path));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sanitize(new ModConfig());
    }

    private static void writeToPath(Path path, ModConfig cfg) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(cfg));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static ModConfig parseAndSanitize(String json) {
        try {
            ModConfig parsed = GSON.fromJson(json, ModConfig.class);
            if (parsed != null) return sanitize(parsed);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sanitize(new ModConfig());
    }

    private static ModConfig copyOf(ModConfig src) {
        return parseAndSanitize(GSON.toJson(src));
    }

    private static ModConfig sanitize(ModConfig cfg) {
        if (cfg.enchantmentMaxLevelMode == null) cfg.enchantmentMaxLevelMode = EnchantmentMaxLevelMode.VANILLA;
        if (cfg.modEnchantmentMaxLevelMode == null) cfg.modEnchantmentMaxLevelMode = EnchantmentMaxLevelMode.VANILLA;
        cfg.enchantmentCustomMaxLevel = Math.clamp(cfg.enchantmentCustomMaxLevel, 1, 255);
        cfg.modEnchantmentCustomMaxLevel = Math.clamp(cfg.modEnchantmentCustomMaxLevel, 1, 255);
        cfg.resonanceMaxBlocks = Math.clamp(cfg.resonanceMaxBlocks, 1, 512);
        if (cfg.siftingJunkBlocks == null) {
            cfg.siftingJunkBlocks = getDefaultSiftingJunkBlocks();
        } else {
            List<String> cleaned = new ArrayList<>();
            for (String entry : cfg.siftingJunkBlocks) {
                if (entry != null) {
                    String trimmed = entry.trim();
                    if (!trimmed.isEmpty()) {
                        cleaned.add(trimmed);
                    }
                }
            }
            cfg.siftingJunkBlocks = cleaned;
        }
        cfg.trophyMaxLevel = Math.clamp(cfg.trophyMaxLevel, 1, 255);
        cfg.trophyHeadBaseChance = clampChance(cfg.trophyHeadBaseChance, 0.08f);
        cfg.trophyHeadLevelMultiplier = clampChance(cfg.trophyHeadLevelMultiplier, 0.0f);
        cfg.trophyEggMinLevel = Math.clamp(cfg.trophyEggMinLevel, 1, 255);
        cfg.trophyEggChance = clampChance(cfg.trophyEggChance, 0.02f);
        return cfg;
    }

    private static float clampChance(float value, float fallback) {
        if (!Float.isFinite(value)) return fallback;
        return Math.clamp(value, 0.0f, 1.0f);
    }
}
