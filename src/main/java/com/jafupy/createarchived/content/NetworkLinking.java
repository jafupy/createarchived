package com.jafupy.createarchived.content;

import java.util.UUID;

import com.jafupy.createarchived.content.accessor.AccessorItem;
import com.jafupy.createarchived.storage.NetworkLink;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class NetworkLinking {
    public static void copyLinkToBlockEntity(Level level, BlockPos pos, ItemStack stack) {
        if (level.isClientSide) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof ArchiveLink link) {
            NetworkLink.get(stack).ifPresentOrElse(link::setArchiveNetworkId, link::archiveNetworkId);
        }
    }

    public static boolean isLinkable(ItemStack stack) {
        return stack.getItem() instanceof NetworkBoundBlockItem || stack.getItem() instanceof AccessorItem
                || AllBlocks.SCHEMATICANNON.isIn(stack);
    }

    public static void assignFrequency(ItemStack stack, Player player, UUID networkId) {
        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof com.simibubi.create.foundation.block.IBE<?> ibe) {
            NetworkLink.set(stack, networkId, ibe.getBlockEntityType());
        } else {
            NetworkLink.set(stack, networkId);
        }
        if (player != null) {
            player.displayClientMessage(Component.translatable("createarchived.network.bound"), true);
        }
    }

    public static void assignFrequencyToInventory(Player player, UUID networkId) {
        for (ItemStack stack : player.getInventory().items) {
            if (isLinkable(stack)) {
                assignFrequency(stack, null, networkId);
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isLinkable(stack)) {
                assignFrequency(stack, null, networkId);
            }
        }
        player.displayClientMessage(Component.translatable("createarchived.network.bound_inventory"), true);
    }

    public static UUID networkFromBlock(Level level, BlockPos pos) {
        LogisticallyLinkedBehaviour behaviour = BlockEntityBehaviour.get(level, pos, LogisticallyLinkedBehaviour.TYPE);
        if (behaviour != null) {
            return behaviour.freqId;
        }
        if (level.getBlockEntity(pos) instanceof ArchiveLink link) {
            return link.archiveNetworkId();
        }
        return null;
    }

    public static InteractionResult tuneHeldItemFromBlock(Level level, BlockPos pos, Player player, ItemStack heldStack) {
        if (!isLinkable(heldStack) || player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        UUID networkId;
        LogisticallyLinkedBehaviour behaviour = BlockEntityBehaviour.get(level, pos, LogisticallyLinkedBehaviour.TYPE);
        if (behaviour != null) {
            if (!level.isClientSide && !behaviour.mayInteractMessage(player)) {
                return InteractionResult.SUCCESS;
            }
            networkId = behaviour.freqId;
        } else {
            networkId = networkFromBlock(level, pos);
        }
        if (networkId == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            assignFrequencyToInventory(player, networkId);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

}
