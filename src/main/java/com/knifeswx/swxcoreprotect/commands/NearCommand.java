package com.knifeswx.swxcoreprotect.commands;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import com.knifeswx.swxcoreprotect.data.LogEntry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class NearCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("swx_co")
                .then(Commands.literal("near")
                        .executes(NearCommand::showNearbyDefault)
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 50))
                                .executes(NearCommand::showNearbyWithRadius))));

        dispatcher.register(Commands.literal("swx_coreprotect")
                .then(Commands.literal("near")
                        .executes(NearCommand::showNearbyDefault)
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 50))
                                .executes(NearCommand::showNearbyWithRadius))));

        dispatcher.register(Commands.literal("swx_core")
                .then(Commands.literal("near")
                        .executes(NearCommand::showNearbyDefault)
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 50))
                                .executes(NearCommand::showNearbyWithRadius))));
    }

    private static int showNearbyDefault(CommandContext<CommandSourceStack> context) {
        return showNearby(context, 10);
    }

    private static int showNearbyWithRadius(CommandContext<CommandSourceStack> context) {
        int radius = IntegerArgumentType.getInteger(context, "radius");
        return showNearby(context, radius);
    }

    private static int showNearby(CommandContext<CommandSourceStack> context, int radius) {
        if (!(context.getSource().getEntity() instanceof ServerPlayer player)) {
            context.getSource().sendFailure(Component.literal("§cThis command is only for players!"));
            return 0;
        }

        if (!context.getSource().hasPermission(2)) {
            context.getSource().sendFailure(Component.literal("§cNo permission!"));
            return 0;
        }

        BlockPos playerPos = player.blockPosition();
        List<LogEntry> entries = SWXCoreProtectMini.getDataManager().getNearbyHistory(player.level, playerPos, radius);

        if (entries.isEmpty()) {
            player.sendSystemMessage(Component.literal("§cNo entries within " + radius + " blocks."));
            return 0;
        }

        player.sendSystemMessage(Component.literal("§7----- §aSWXCoreProtect Near §7-----"));
        player.sendSystemMessage(Component.literal("§7Found §f" + entries.size() + " §7entries within §f" + radius + " §7blocks:"));

        int maxShow = Math.min(entries.size(), 20);
        for (int i = 0; i < maxShow; i++) {
            LogEntry entry = entries.get(i);
            player.sendSystemMessage(Component.literal(entry.getFormattedMessage()));
        }

        if (entries.size() > 20) {
            player.sendSystemMessage(Component.literal("§7... and " + (entries.size() - 20) + " more entries"));
        }

        player.sendSystemMessage(Component.literal("§7-----------------------------"));

        return 1;
    }
}
