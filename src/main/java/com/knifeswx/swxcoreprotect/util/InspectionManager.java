package com.knifeswx.swxcoreprotect.util;

import com.knifeswx.swxcoreprotect.data.LogEntry;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InspectionManager {
    private static final Map<UUID, Boolean> inspectingPlayers = new ConcurrentHashMap<>();
    private static final Map<UUID, List<LogEntry>> lastResults = new ConcurrentHashMap<>();

    public static boolean toggleInspection(ServerPlayer player) {
        UUID playerId = player.getUUID();
        boolean currentState = inspectingPlayers.getOrDefault(playerId, false);
        boolean newState = !currentState;

        if (newState) {
            inspectingPlayers.put(playerId, true);
        } else {
            inspectingPlayers.remove(playerId);
        }

        return newState;
    }

    public static boolean isInspecting(ServerPlayer player) {
        return inspectingPlayers.getOrDefault(player.getUUID(), false);
    }

    public static void setLastResults(ServerPlayer player, List<LogEntry> results) {
        lastResults.put(player.getUUID(), new ArrayList<>(results));
    }

    public static List<LogEntry> getLastResults(ServerPlayer player) {
        return lastResults.get(player.getUUID());
    }

    public static void clearInspection(ServerPlayer player) {
        inspectingPlayers.remove(player.getUUID());
        lastResults.remove(player.getUUID());
    }
}
