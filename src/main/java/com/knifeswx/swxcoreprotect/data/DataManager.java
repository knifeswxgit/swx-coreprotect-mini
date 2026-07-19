package com.knifeswx.swxcoreprotect.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import com.knifeswx.swxcoreprotect.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class DataManager {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .create();

    private final Map<String, List<LogEntry>> blockLogs = new ConcurrentHashMap<>();
    private final Map<String, List<LogEntry>> containerLogs = new ConcurrentHashMap<>();
    private final Path dataDirectory;

    public DataManager() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            this.dataDirectory = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                    .resolve("swxcoreprotect_data");
        } else {
            this.dataDirectory = Paths.get("world/swxcoreprotect_data");
        }

        try {
            Files.createDirectories(dataDirectory);
            loadData();
        } catch (IOException e) {
            SWXCoreProtectMini.LOGGER.error("Failed to create data directory: ", e);
        }
    }

    public void logBlockAction(Level level, BlockPos pos, String playerName, String action, String blockType) {
        if (ModConfig.STORAGE_TYPE.get() == ModConfig.StorageType.SQLITE) {
            SWXCoreProtectMini.getDatabaseManager().logBlockActionOptimized(level, pos, playerName, action, blockType);
            return;
        }

        String key = getLocationKey(level, pos);
        LogEntry entry = new LogEntry(
                LocalDateTime.now(),
                playerName,
                action,
                blockType,
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                level.dimension().location().toString()
        );

        blockLogs.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        cleanOldEntries();
        saveDataAsync();
    }

    public void logContainerAction(Level level, BlockPos pos, String playerName, String action, String itemType, int count) {
        if (!ModConfig.ENABLE_CONTAINER_TRACKING.get()) return;

        if (ModConfig.STORAGE_TYPE.get() == ModConfig.StorageType.SQLITE) {
            SWXCoreProtectMini.getDatabaseManager().logContainerActionOptimized(level, pos, playerName, action, itemType, count);
            return;
        }

        String key = getLocationKey(level, pos);
        LogEntry entry = new LogEntry(
                LocalDateTime.now(),
                playerName,
                action,
                itemType + " x" + count,
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                level.dimension().location().toString()
        );
        containerLogs.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        cleanOldEntries();
        saveDataAsync();
    }

    public List<LogEntry> getBlockHistory(Level level, BlockPos pos) {
        if (ModConfig.STORAGE_TYPE.get() == ModConfig.StorageType.SQLITE && SWXCoreProtectMini.getDatabaseManager().isConnected()) {
            return SWXCoreProtectMini.getDatabaseManager().getBlockHistoryOptimized(level, pos);
        } else {
            return getBlockHistoryFromJson(level, pos);
        }
    }

    private List<LogEntry> getBlockHistoryFromJson(Level level, BlockPos pos) {
        String key = getLocationKey(level, pos);
        List<LogEntry> entries = blockLogs.getOrDefault(key, new ArrayList<>());

        return entries.stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .collect(Collectors.toList());
    }

    public List<LogEntry> getContainerHistory(Level level, BlockPos pos) {
        if (ModConfig.STORAGE_TYPE.get() == ModConfig.StorageType.SQLITE && SWXCoreProtectMini.getDatabaseManager().isConnected()) {
            return SWXCoreProtectMini.getDatabaseManager().getContainerHistoryOptimized(level, pos);
        } else {
            return getContainerHistoryFromJson(level, pos);
        }
    }

    private List<LogEntry> getContainerHistoryFromJson(Level level, BlockPos pos) {
        String key = getLocationKey(level, pos);
        List<LogEntry> entries = containerLogs.getOrDefault(key, new ArrayList<>());

        return entries.stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .collect(Collectors.toList());
    }

    public List<LogEntry> getNearbyHistory(Level level, BlockPos centerPos, int radius) {
        List<LogEntry> entries = new ArrayList<>();

        for (int x = centerPos.getX() - radius; x <= centerPos.getX() + radius; x++) {
            for (int z = centerPos.getZ() - radius; z <= centerPos.getZ() + radius; z++) {
                for (int y = Math.max(level.getMinBuildHeight(), centerPos.getY() - radius);
                     y <= Math.min(level.getMaxBuildHeight(), centerPos.getY() + radius); y++) {

                    String key = getLocationKey(level, new BlockPos(x, y, z));

                    if (blockLogs.containsKey(key)) {
                        entries.addAll(blockLogs.get(key));
                    }
                    if (containerLogs.containsKey(key)) {
                        entries.addAll(containerLogs.get(key));
                    }
                }
            }
        }

        return entries.stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .limit(100)
                .collect(Collectors.toList());
    }

    private String getLocationKey(Level level, BlockPos pos) {
        return level.dimension().location().toString() + ":" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }

    private void cleanOldEntries() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(ModConfig.MAX_DAYS_HISTORY.get());

        blockLogs.values().forEach(list -> list.removeIf(entry -> entry.getTimestamp().isBefore(cutoff)));
        containerLogs.values().forEach(list -> list.removeIf(entry -> entry.getTimestamp().isBefore(cutoff)));

        blockLogs.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        containerLogs.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    private void saveDataAsync() {
        new Thread(this::saveData).start();
    }

    private void saveData() {
        try {
            File blockFile = dataDirectory.resolve("block_logs.json").toFile();
            try (FileWriter writer = new FileWriter(blockFile)) {
                GSON.toJson(blockLogs, writer);
            }

            File containerFile = dataDirectory.resolve("container_logs.json").toFile();
            try (FileWriter writer = new FileWriter(containerFile)) {
                GSON.toJson(containerLogs, writer);
            }

        } catch (IOException e) {
            SWXCoreProtectMini.LOGGER.error("Failed to save data: ", e);
        }
    }

    private void loadData() {
        try {
            File blockFile = dataDirectory.resolve("block_logs.json").toFile();
            if (blockFile.exists()) {
                try (FileReader reader = new FileReader(blockFile)) {
                    Type type = new TypeToken<Map<String, List<LogEntry>>>(){}.getType();
                    Map<String, List<LogEntry>> loaded = GSON.fromJson(reader, type);
                    if (loaded != null) {
                        blockLogs.putAll(loaded);
                    }
                }
            }

            File containerFile = dataDirectory.resolve("container_logs.json").toFile();
            if (containerFile.exists()) {
                try (FileReader reader = new FileReader(containerFile)) {
                    Type type = new TypeToken<Map<String, List<LogEntry>>>(){}.getType();
                    Map<String, List<LogEntry>> loaded = GSON.fromJson(reader, type);
                    if (loaded != null) {
                        containerLogs.putAll(loaded);
                    }
                }
            }

        } catch (IOException e) {
            SWXCoreProtectMini.LOGGER.error("Failed to load data: ", e);
        }
    }

    public void shutdown() {
        saveData();
    }
}
