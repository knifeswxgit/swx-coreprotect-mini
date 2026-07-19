package com.knifeswx.swxcoreprotect.events;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class BlockEventHandler {

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getPlayer() instanceof ServerPlayer player) {
            BlockPos pos = event.getPos();
            BlockState state = event.getState();
            String blockName = state.getBlock().getName().getString();

            if (SWXCoreProtectMini.getDataManager() != null) {
                SWXCoreProtectMini.getDataManager().logBlockAction(
                    player.level,
                    pos,
                    player.getName().getString(),
                    "broke",
                    blockName
                );
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            BlockPos pos = event.getPos();
            String blockName = event.getPlacedBlock().getBlock().getName().getString();

            if (SWXCoreProtectMini.getDataManager() != null) {
                SWXCoreProtectMini.getDataManager().logBlockAction(
                    (Level) event.getLevel(),
                    pos,
                    player.getName().getString(),
                    "placed",
                    blockName
                );
            }
        }
    }
}
