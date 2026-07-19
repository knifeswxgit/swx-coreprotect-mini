package com.knifeswx.swxcoreprotect.events;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ContainerEventHandler {

    @SubscribeEvent
    public void onContainerPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            Block block = event.getPlacedBlock().getBlock();

            if (isContainer(block)) {
                BlockPos pos = event.getPos();
                String containerName = getContainerName(block);

                SWXCoreProtectMini.getDataManager().logBlockAction(
                    player.level,
                    pos,
                    player.getName().getString(),
                    "placed",
                    containerName
                );
            }
        }
    }

    @SubscribeEvent
    public void onContainerBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getPlayer() instanceof ServerPlayer player) {
            Block block = event.getState().getBlock();

            if (isContainer(block)) {
                BlockPos pos = event.getPos();
                String containerName = getContainerName(block);

                SWXCoreProtectMini.getDataManager().logBlockAction(
                    player.level,
                    pos,
                    player.getName().getString(),
                    "broke",
                    containerName
                );
            }
        }
    }

    @SubscribeEvent
    public void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity().level.isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            BlockPos pos = findContainerPosition(player);
            if (pos != null) {
                BlockEntity blockEntity = player.level.getBlockEntity(pos);
                if (blockEntity != null) {
                    String containerName = getContainerNameFromEntity(blockEntity);

                    SWXCoreProtectMini.getDataManager().logContainerAction(
                        player.level,
                        pos,
                        player.getName().getString(),
                        "opened",
                        containerName,
                        1
                    );
                }
            }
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

    private String getContainerName(Block block) {
        if (block instanceof ChestBlock) return "chest";
        if (block instanceof TrappedChestBlock) return "trapped chest";
        if (block instanceof EnderChestBlock) return "ender chest";
        if (block instanceof FurnaceBlock) return "furnace";
        if (block instanceof ShulkerBoxBlock) return "shulker box";
        if (block instanceof BarrelBlock) return "barrel";
        if (block instanceof HopperBlock) return "hopper";
        if (block instanceof DispenserBlock) return "dispenser";
        if (block instanceof DropperBlock) return "dropper";
        return block.getName().getString();
    }

    private String getContainerNameFromEntity(BlockEntity entity) {
        if (entity instanceof ChestBlockEntity) return "chest";
        if (entity instanceof FurnaceBlockEntity) return "furnace";
        if (entity instanceof ShulkerBoxBlockEntity) return "shulker box";
        return entity.getBlockState().getBlock().getName().getString();
    }

    private BlockPos findContainerPosition(ServerPlayer player) {
        BlockPos playerPos = player.blockPosition();

        for (int x = -5; x <= 5; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos checkPos = playerPos.offset(x, y, z);
                    Block block = player.level.getBlockState(checkPos).getBlock();

                    if (isContainer(block)) {
                        return checkPos;
                    }
                }
            }
        }

        return null;
    }
}
