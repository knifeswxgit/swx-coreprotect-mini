package com.knifeswx.swxcoreprotect.data;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class LogEntry {
    private LocalDateTime timestamp;
    private String playerName;
    private String action;
    private String blockType;
    private int x, y, z;
    private String dimension;

    public LogEntry(LocalDateTime timestamp, String playerName, String action, String blockType, int x, int y, int z, String dimension) {
        this.timestamp = timestamp;
        this.playerName = playerName;
        this.action = action;
        this.blockType = blockType;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getPlayerName() { return playerName; }
    public String getAction() { return action; }
    public String getBlockType() { return blockType; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public String getDimension() { return dimension; }

    public String getTimeAgo() {
        LocalDateTime now = LocalDateTime.now();
        long seconds = ChronoUnit.SECONDS.between(timestamp, now);
        long minutes = ChronoUnit.MINUTES.between(timestamp, now);
        long hours = ChronoUnit.HOURS.between(timestamp, now);
        long days = ChronoUnit.DAYS.between(timestamp, now);

        if (seconds < 60) {
            return seconds + "s ago";
        } else if (minutes < 60) {
            return minutes + "m ago";
        } else if (hours < 24) {
            return hours + "h ago";
        } else {
            return days + "d ago";
        }
    }

    public String getFormattedMessage() {
        return String.format("§7%s §f- §a%s §f%s §e%s §7(%d, %d, %d)",
                getTimeAgo(), playerName, action, blockType, x, y, z);
    }
}
