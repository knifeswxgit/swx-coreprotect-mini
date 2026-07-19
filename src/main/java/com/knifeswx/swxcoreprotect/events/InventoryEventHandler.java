package com.knifeswx.swxcoreprotect.events;

import com.knifeswx.swxcoreprotect.SWXCoreProtectMini;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InventoryEventHandler {

    private static final Map<UUID, Map<Integer, ItemStack>> containerSnapshots = new HashMap<>();

    @SubscribeEvent
    public void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity().level.isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            BlockPos containerPos = findNearbyContainer(player);
            if (containerPos != null) {
                BlockEntity blockEntity = player.level.getBlockEntity(containerPos);
                if (blockEntity != null && isTrackableContainer(blockEntity)) {
                    String containerName = getContainerName(player.level.getBlockState(containerPos).getBlock());
                    SWXCoreProtectMini.getDataManager().logContainerAction(
                        player.level, containerPos, player.getName().getString(),
                        "opened", containerName, 1
                    );

                    Map<Integer, ItemStack> snapshot = createInventorySnapshot(blockEntity);
                    containerSnapshots.put(player.getUUID(), snapshot);
                }
            }
        }
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity().level.isClientSide()) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            UUID playerId = player.getUUID();

            if (containerSnapshots.containsKey(playerId)) {
                BlockPos containerPos = findNearbyContainer(player);
                if (containerPos != null) {
                    BlockEntity blockEntity = player.level.getBlockEntity(containerPos);
                    if (blockEntity != null && isTrackableContainer(blockEntity)) {
                        Map<Integer, ItemStack> oldSnapshot = containerSnapshots.get(playerId);
                        Map<Integer, ItemStack> newSnapshot = createInventorySnapshot(blockEntity);

                        compareAndLogChanges(player, containerPos, oldSnapshot, newSnapshot);
                    }
                }

                containerSnapshots.remove(playerId);
            }
        }
    }

    private BlockPos findNearbyContainer(ServerPlayer player) {
        BlockPos playerPos = player.blockPosition();

        for (int x = -5; x <= 5; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos checkPos = playerPos.offset(x, y, z);
                    Block block = player.level.getBlockState(checkPos).getBlock();

                    if (isContainerBlock(block)) {
                        return checkPos;
                    }
                }
            }
        }

        return null;
    }

    private boolean isContainerBlock(Block block) {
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

    private boolean isTrackableContainer(BlockEntity blockEntity) {
        try {
            return blockEntity instanceof net.minecraft.world.Container;
        } catch (Exception e) {
            return false;
        }
    }

    private Map<Integer, ItemStack> createInventorySnapshot(BlockEntity blockEntity) {
        Map<Integer, ItemStack> snapshot = new HashMap<>();

        if (blockEntity instanceof net.minecraft.world.Container container) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty()) {
                    snapshot.put(i, stack.copy());
                }
            }
        }

        return snapshot;
    }

    private void compareAndLogChanges(ServerPlayer player, BlockPos containerPos,
                                    Map<Integer, ItemStack> oldSnapshot,
                                    Map<Integer, ItemStack> newSnapshot) {

        String playerName = player.getName().getString();

        for (Map.Entry<Integer, ItemStack> entry : oldSnapshot.entrySet()) {
            int slot = entry.getKey();
            ItemStack oldStack = entry.getValue();
            ItemStack newStack = newSnapshot.getOrDefault(slot, ItemStack.EMPTY);

            if (newStack.isEmpty() || newStack.getCount() < oldStack.getCount()) {
                int removedCount = oldStack.getCount() - (newStack.isEmpty() ? 0 : newStack.getCount());
                String itemName = getItemDisplayName(oldStack);

                SWXCoreProtectMini.getDataManager().logContainerAction(
                    player.level, containerPos, playerName,
                    "took", itemName, removedCount
                );
            }
        }

        for (Map.Entry<Integer, ItemStack> entry : newSnapshot.entrySet()) {
            int slot = entry.getKey();
            ItemStack newStack = entry.getValue();
            ItemStack oldStack = oldSnapshot.getOrDefault(slot, ItemStack.EMPTY);

            if (oldStack.isEmpty() || newStack.getCount() > oldStack.getCount()) {
                int addedCount = newStack.getCount() - (oldStack.isEmpty() ? 0 : oldStack.getCount());
                String itemName = getItemDisplayName(newStack);

                SWXCoreProtectMini.getDataManager().logContainerAction(
                    player.level, containerPos, playerName,
                    "put", itemName, addedCount
                );
            }
        }
    }

    private String getItemDisplayName(ItemStack stack) {
        try {
            return stack.getDisplayName().getString();
        } catch (Exception e) {
            return stack.getItem().toString();
        }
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
}
