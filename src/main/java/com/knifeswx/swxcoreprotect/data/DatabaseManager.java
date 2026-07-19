package com.knifeswx.swxcoreprotect.data;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import com.knifeswx.swxcoreprotect.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.File;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseManager {
    private static final String DB_NAME = "swxcoreprotect.db";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private Connection connection;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final File dataDirectory;

    public DatabaseManager() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            this.dataDirectory = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                    .resolve("swxcoreprotect_data").toFile();
        } else {
            this.dataDirectory = new File("world/swxcoreprotect_data");
        }

        dataDirectory.mkdirs();
        initializeDatabase();
    }

    private boolean isSQLiteAvailable() {
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection testConn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
                return testConn != null && !testConn.isClosed();
            }
        } catch (SQLException e) {
            SWXCoreProtectMini.LOGGER.warn("Failed to create SQLite connection: " + e.getMessage());
            return false;
        } catch (Exception e) {
            SWXCoreProtectMini.LOGGER.warn("SQLite check failed: " + e.getMessage());
            return false;
        }
    }

    private void initializeDatabase() {
        try {
            if (!isSQLiteAvailable()) {
                SWXCoreProtectMini.LOGGER.warn("SQLite driver unavailable or conflicting. Falling back to JSON.");
                return;
            }

            String url = "jdbc:sqlite:" + new File(dataDirectory, DB_NAME).getAbsolutePath();
            connection = DriverManager.getConnection(url);

            createTables();

            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute("PRAGMA synchronous=NORMAL");
                stmt.execute("PRAGMA cache_size=10000");
                stmt.execute("PRAGMA temp_store=MEMORY");
            }
        } catch (SQLException e) {
            SWXCoreProtectMini.LOGGER.error("Database init failed, falling back to JSON: ", e);
            connection = null;
        }
    }

    private void createTables() throws SQLException {
        String createLogsTable = """
            CREATE TABLE IF NOT EXISTS logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp TEXT NOT NULL,
                player_name TEXT NOT NULL,
                action TEXT NOT NULL,
                block_type TEXT NOT NULL,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                dimension TEXT NOT NULL,
                log_type TEXT NOT NULL
            )
        """;

        String createIndexes = """
            CREATE INDEX IF NOT EXISTS idx_location ON logs(x, y, z, dimension);
            CREATE INDEX IF NOT EXISTS idx_timestamp ON logs(timestamp);
            CREATE INDEX IF NOT EXISTS idx_player ON logs(player_name);
            CREATE INDEX IF NOT EXISTS idx_type ON logs(log_type);
        """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createLogsTable);
            stmt.execute(createIndexes);
        }
    }

    public void logBlockAction(Level level, BlockPos pos, String playerName, String action, String blockType) {
        if (!ModConfig.ENABLE_BLOCK_TRACKING.get()) return;

        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO logs (timestamp, player_name, action, block_type, x, y, z, dimension, log_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, LocalDateTime.now().format(FORMATTER));
                pstmt.setString(2, playerName);
                pstmt.setString(3, action);
                pstmt.setString(4, blockType);
                pstmt.setInt(5, pos.getX());
                pstmt.setInt(6, pos.getY());
                pstmt.setInt(7, pos.getZ());
                pstmt.setString(8, level.dimension().location().toString());
                pstmt.setString(9, "block");

                pstmt.executeUpdate();
            } catch (SQLException e) {
                SWXCoreProtectMini.LOGGER.error("DB write error: ", e);
            }
        }, executor);
    }

    public void logContainerAction(Level level, BlockPos pos, String playerName, String action, String itemType, int count) {
        if (!ModConfig.ENABLE_CONTAINER_TRACKING.get()) return;

        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO logs (timestamp, player_name, action, block_type, x, y, z, dimension, log_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, LocalDateTime.now().format(FORMATTER));
                pstmt.setString(2, playerName);
                pstmt.setString(3, action);
                pstmt.setString(4, itemType + " x" + count);
                pstmt.setInt(5, pos.getX());
                pstmt.setInt(6, pos.getY());
                pstmt.setInt(7, pos.getZ());
                pstmt.setString(8, level.dimension().location().toString());
                pstmt.setString(9, "container");

                pstmt.executeUpdate();
            } catch (SQLException e) {
                SWXCoreProtectMini.LOGGER.error("DB write error: ", e);
            }
        }, executor);
    }

    public List<LogEntry> getBlockHistory(Level level, BlockPos pos) {
        String sql = "SELECT * FROM logs WHERE x = ? AND y = ? AND z = ? AND dimension = ? AND log_type = 'block' ORDER BY timestamp DESC LIMIT 100";
        return executeQueryForEntries(sql, pos.getX(), pos.getY(), pos.getZ(), level.dimension().location().toString());
    }

    public List<LogEntry> getContainerHistory(Level level, BlockPos pos) {
        String sql = "SELECT * FROM logs WHERE x = ? AND y = ? AND z = ? AND dimension = ? AND log_type = 'container' ORDER BY timestamp DESC LIMIT 100";
        return executeQueryForEntries(sql, pos.getX(), pos.getY(), pos.getZ(), level.dimension().location().toString());
    }

    public List<LogEntry> getNearbyHistory(Level level, BlockPos centerPos, int radius) {
        String sql = """
            SELECT * FROM logs
            WHERE x BETWEEN ? AND ?
            AND y BETWEEN ? AND ?
            AND z BETWEEN ? AND ?
            AND dimension = ?
            ORDER BY timestamp DESC
            LIMIT 100
        """;

        return executeQueryForEntries(sql,
            centerPos.getX() - radius, centerPos.getX() + radius,
            centerPos.getY() - radius, centerPos.getY() + radius,
            centerPos.getZ() - radius, centerPos.getZ() + radius,
            level.dimension().location().toString()
        );
    }

    private List<LogEntry> executeQueryForEntries(String query, Object... params) {
        List<LogEntry> entries = new ArrayList<>();
        if (connection == null) {
            return entries;
        }
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime timestamp = LocalDateTime.parse(rs.getString("timestamp"), FORMATTER);
                    String playerName = rs.getString("player_name");
                    String action = rs.getString("action");
                    String blockType = rs.getString("block_type");
                    int x = rs.getInt("x");
                    int y = rs.getInt("y");
                    int z = rs.getInt("z");
                    String dimension = rs.getString("dimension");

                    entries.add(new LogEntry(timestamp, playerName, action, blockType, x, y, z, dimension));
                }
            }
        } catch (SQLException e) {
            SWXCoreProtectMini.LOGGER.error("DB read error: ", e);
        }

        return entries;
    }

    public void cleanOldEntries() {
        CompletableFuture.runAsync(() -> {
            if (connection == null) return;

            String sql = "DELETE FROM logs WHERE timestamp < ?";
            LocalDateTime cutoff = LocalDateTime.now().minusDays(ModConfig.MAX_DAYS_HISTORY.get());

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, cutoff.format(FORMATTER));
                int deleted = pstmt.executeUpdate();

                if (deleted > 0) {
                    SWXCoreProtectMini.LOGGER.info("Removed {} old entries", deleted);
                    try (Statement stmt = connection.createStatement()) {
                        stmt.execute("VACUUM");
                    }
                }
            } catch (SQLException e) {
                SWXCoreProtectMini.LOGGER.error("DB cleanup error: ", e);
            }
        }, executor);
    }

    private final java.util.concurrent.ConcurrentHashMap<String, List<LogEntry>> queryCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, Long> cacheTimestamps = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long CACHE_TTL = 30000;

    private List<LogEntry> getCachedQuery(String cacheKey) {
        Long timestamp = cacheTimestamps.get(cacheKey);
        if (timestamp != null && System.currentTimeMillis() - timestamp < CACHE_TTL) {
            return queryCache.get(cacheKey);
        }
        return null;
    }

    private void cacheQuery(String cacheKey, List<LogEntry> results) {
        queryCache.put(cacheKey, new ArrayList<>(results));
        cacheTimestamps.put(cacheKey, System.currentTimeMillis());
    }

    public List<LogEntry> getBlockHistoryOptimized(Level level, BlockPos pos) {
        String cacheKey = "block_" + level.dimension().location() + "_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

        List<LogEntry> cached = getCachedQuery(cacheKey);
        if (cached != null) {
            return cached;
        }

        String sql = "SELECT * FROM logs WHERE x = ? AND y = ? AND z = ? AND dimension = ? AND log_type = 'block' ORDER BY timestamp DESC LIMIT 100";
        List<LogEntry> results = executeQueryForEntries(sql, pos.getX(), pos.getY(), pos.getZ(), level.dimension().location().toString());

        cacheQuery(cacheKey, results);
        return results;
    }

    public List<LogEntry> getContainerHistoryOptimized(Level level, BlockPos pos) {
        String cacheKey = "container_" + level.dimension().location() + "_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

        List<LogEntry> cached = getCachedQuery(cacheKey);
        if (cached != null) {
            return cached;
        }

        String sql = "SELECT * FROM logs WHERE x = ? AND y = ? AND z = ? AND dimension = ? AND log_type = 'container' ORDER BY timestamp DESC LIMIT 100";
        List<LogEntry> results = executeQueryForEntries(sql, pos.getX(), pos.getY(), pos.getZ(), level.dimension().location().toString());

        cacheQuery(cacheKey, results);
        return results;
    }

    public void logBlockActionOptimized(Level level, BlockPos pos, String playerName, String action, String blockType) {
        if (!ModConfig.ENABLE_BLOCK_TRACKING.get()) return;
        if (!isConnected()) return;

        String sql = "INSERT INTO logs (timestamp, player_name, action, block_type, x, y, z, dimension, log_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        addToBatch(sql,
            LocalDateTime.now().format(FORMATTER),
            playerName, action, blockType,
            pos.getX(), pos.getY(), pos.getZ(),
            level.dimension().location().toString(),
            "block"
        );

        forceBatchFlush();

        String cacheKey = "block_" + level.dimension().location() + "_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
        queryCache.remove(cacheKey);
        cacheTimestamps.remove(cacheKey);
    }

    public void logContainerActionOptimized(Level level, BlockPos pos, String playerName, String action, String itemType, int count) {
        if (!ModConfig.ENABLE_CONTAINER_TRACKING.get()) return;

        String sql = "INSERT INTO logs (timestamp, player_name, action, block_type, x, y, z, dimension, log_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        addToBatch(sql,
            LocalDateTime.now().format(FORMATTER),
            playerName, action, itemType + " x" + count,
            pos.getX(), pos.getY(), pos.getZ(),
            level.dimension().location().toString(),
            "container"
        );

        forceBatchFlush();

        String cacheKey = "container_" + level.dimension().location() + "_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
        queryCache.remove(cacheKey);
        cacheTimestamps.remove(cacheKey);
    }

    public void cleanupCache() {
        long now = System.currentTimeMillis();
        cacheTimestamps.entrySet().removeIf(entry -> {
            if (now - entry.getValue() > CACHE_TTL) {
                queryCache.remove(entry.getKey());
                return true;
            }
            return false;
        });
    }

    private final List<BatchOperation> batchQueue = new ArrayList<>();
    private static final int BATCH_SIZE = 1000;

    private static class BatchOperation {
        final String sql;
        final Object[] params;

        BatchOperation(String sql, Object[] params) {
            this.sql = sql;
            this.params = params;
        }
    }

    public void addToBatch(String sql, Object... params) {
        synchronized (batchQueue) {
            batchQueue.add(new BatchOperation(sql, params));
            if (batchQueue.size() >= BATCH_SIZE) {
                flushBatch();
            }
        }
    }

    public void forceBatchFlush() {
        flushBatch();
    }

    private void flushBatch() {
        if (batchQueue.isEmpty()) return;

        CompletableFuture.runAsync(() -> {
            List<BatchOperation> toProcess;
            synchronized (batchQueue) {
                toProcess = new ArrayList<>(batchQueue);
                batchQueue.clear();
            }

            try {
                connection.setAutoCommit(false);

                PreparedStatement pstmt = null;
                String currentSql = null;

                for (BatchOperation op : toProcess) {
                    if (!op.sql.equals(currentSql)) {
                        if (pstmt != null) {
                            pstmt.executeBatch();
                            pstmt.close();
                        }
                        pstmt = connection.prepareStatement(op.sql);
                        currentSql = op.sql;
                    }

                    for (int i = 0; i < op.params.length; i++) {
                        pstmt.setObject(i + 1, op.params[i]);
                    }
                    pstmt.addBatch();
                }

                if (pstmt != null) {
                    pstmt.executeBatch();
                    pstmt.close();
                }

                connection.commit();
                connection.setAutoCommit(true);

            } catch (SQLException e) {
                try {
                    connection.rollback();
                    connection.setAutoCommit(true);
                } catch (SQLException rollbackEx) {
                    SWXCoreProtectMini.LOGGER.error("Rollback error: ", rollbackEx);
                }
                SWXCoreProtectMini.LOGGER.error("Batch operation error: ", e);
            }
        }, executor);
    }

    public void shutdown() {
        flushBatch();

        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            SWXCoreProtectMini.LOGGER.error("DB close error: ", e);
        }
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed() && isSQLiteAvailable();
        } catch (SQLException e) {
            return false;
        }
    }
}
