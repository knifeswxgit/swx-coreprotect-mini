package com.knifeswx.swxcoreprotect.commands;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import com.knifeswx.swxcoreprotect.config.ModConfig;
import com.knifeswx.swxcoreprotect.data.LogEntry;
import com.knifeswx.swxcoreprotect.util.InspectionManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class InspectCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("swx_co")
                .then(Commands.literal("i")
                        .executes(InspectCommand::toggleInspection))
                .then(Commands.literal("i")
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(InspectCommand::showPage))));

        dispatcher.register(Commands.literal("swx_coreprotect")
                .then(Commands.literal("i")
                        .executes(InspectCommand::toggleInspection))
                .then(Commands.literal("i")
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(InspectCommand::showPage))));

        dispatcher.register(Commands.literal("swx_core")
                .then(Commands.literal("i")
                        .executes(InspectCommand::toggleInspection))
                .then(Commands.literal("i")
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(InspectCommand::showPage))));
    }

    private static int toggleInspection(CommandContext<CommandSourceStack> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayer player)) {
            context.getSource().sendFailure(Component.literal("§cThis command is only for players!"));
            return 0;
        }

        if (!context.getSource().hasPermission(2)) {
            context.getSource().sendFailure(Component.literal("§cNo permission!"));
            return 0;
        }

        boolean isInspecting = InspectionManager.toggleInspection(player);

        if (isInspecting) {
            player.sendSystemMessage(Component.literal("§aSWXCoreProtect §7- §fInspection §aenabled§f. Left-click a block to view history."));
        } else {
            player.sendSystemMessage(Component.literal("§aSWXCoreProtect §7- §fInspection §cdisabled§f."));
        }

        return 1;
    }

    private static int showPage(CommandContext<CommandSourceStack> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayer player)) {
            context.getSource().sendFailure(Component.literal("§cThis command is only for players!"));
            return 0;
        }

        int page = IntegerArgumentType.getInteger(context, "page");
        List<LogEntry> lastResults = InspectionManager.getLastResults(player);

        if (lastResults == null || lastResults.isEmpty()) {
            player.sendSystemMessage(Component.literal("§cNo data. Inspect a block first."));
            return 0;
        }

        showResults(player, lastResults, page);
        return 1;
    }

    public static void showResults(ServerPlayer player, List<LogEntry> entries, int page) {
        int maxPerPage = ModConfig.MAX_RESULTS_PER_PAGE.get();
        int totalPages = (int) Math.ceil((double) entries.size() / maxPerPage);

        if (page > totalPages) {
            player.sendSystemMessage(Component.literal("§cPage " + page + " does not exist. Total: " + totalPages));
            return;
        }

        int startIndex = (page - 1) * maxPerPage;
        int endIndex = Math.min(startIndex + maxPerPage, entries.size());

        player.sendSystemMessage(Component.literal("§7----- §aSWXCoreProtect §7-----"));
        player.sendSystemMessage(Component.literal("§7Page §f" + page + "§7/§f" + totalPages + " §7(§f" + entries.size() + " §7entries)"));

        for (int i = startIndex; i < endIndex; i++) {
            LogEntry entry = entries.get(i);
            player.sendSystemMessage(Component.literal(entry.getFormattedMessage()));
        }

        if (totalPages > 1) {
            net.minecraft.network.chat.MutableComponent navigation = Component.literal("§7");

            if (page > 1) {
                net.minecraft.network.chat.MutableComponent prevButton = Component.literal("§a<< ")
                    .withStyle(style -> style.withClickEvent(
                        new net.minecraft.network.chat.ClickEvent(
                            net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND,
                            "/swx_co i " + (page - 1)
                        )
                    ).withHoverEvent(
                        new net.minecraft.network.chat.HoverEvent(
                            net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                            Component.literal("Previous page")
                        )
                    ));
                navigation.append(prevButton);
            }

            navigation.append(Component.literal("Page " + page));

            if (page < totalPages) {
                net.minecraft.network.chat.MutableComponent nextButton = Component.literal(" §a>>")
                    .withStyle(style -> style.withClickEvent(
                        new net.minecraft.network.chat.ClickEvent(
                            net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND,
                            "/swx_co i " + (page + 1)
                        )
                    ).withHoverEvent(
                        new net.minecraft.network.chat.HoverEvent(
                            net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                            Component.literal("Next page")
                        )
                    ));
                navigation.append(nextButton);
            }

            player.sendSystemMessage(navigation);
        }

        player.sendSystemMessage(Component.literal("§7-------------------------"));

        InspectionManager.setLastResults(player, entries);
    }
}
