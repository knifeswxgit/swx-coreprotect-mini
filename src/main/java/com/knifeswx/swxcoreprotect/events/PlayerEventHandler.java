package com.knifeswx.swxcoreprotect.events;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import com.knifeswx.swxcoreprotect.commands.InspectCommand;
import com.knifeswx.swxcoreprotect.data.LogEntry;
import com.knifeswx.swxcoreprotect.util.InspectionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

public class PlayerEventHandler {

    @SubscribeEvent
    public void onPlayerLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            if (InspectionManager.isInspecting(player)) {
                event.setCanceled(true);
                event.setResult(Event.Result.DENY);

                BlockPos pos = event.getPos();
                List<LogEntry> history = SWXCoreProtectMini.getDataManager().getBlockHistory(player.level, pos);

                if (history.isEmpty()) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cNo records for this block."));
                } else {
                    InspectCommand.showResults(player, history, 1);
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            if (InspectionManager.isInspecting(player)) {
                Block block = event.getLevel().getBlockState(event.getPos()).getBlock();

                if (isContainer(block)) {
                    event.setCanceled(true);
                    event.setResult(Event.Result.DENY);

                    BlockPos pos = event.getPos();
                    List<LogEntry> history = SWXCoreProtectMini.getDataManager().getContainerHistory(player.level, pos);

                    if (history.isEmpty()) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cNo records for this container."));
                    } else {
                        InspectCommand.showResults(player, history, 1);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InspectionManager.clearInspection(player);
        }
    }

    private boolean isContainer(Block block) {
        return block instanceof ChestBlock ||
               block instanceof FurnaceBlock ||
               block instanceof ShulkerBoxBlock ||
               block instanceof EnderChestBlock ||
               block instanceof TrappedChestBlock ||
               block instanceof BarrelBlock ||
               block instanceof HopperBlock ||
               block instanceof DispenserBlock ||
               block instanceof DropperBlock;
    }
}
