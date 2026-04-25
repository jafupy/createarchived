package com.jafupy.createarchived.content.schematicannon;

import java.util.UUID;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.NetworkLinking;
import com.jafupy.createarchived.storage.NetworkLink;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = CreateArchived.MODID)
public class ArchiveSchematicannonEvents {
    @SubscribeEvent
    public static void bindSchematicannon(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (player == null || player.isShiftKeyDown()) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(event.getPos());
        if (!(blockEntity instanceof SchematicannonBlockEntity schematicannon)) {
            return;
        }

        ItemStack held = event.getItemStack();
        UUID heldNetwork = NetworkLink.get(held).orElse(null);
        if (heldNetwork != null) {
            if (!level.isClientSide) {
                ArchiveSchematicannonLink.set(schematicannon, heldNetwork);
                player.displayClientMessage(Component.translatable("createarchived.network.bound"), true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            event.setCanceled(true);
            return;
        }

        if (NetworkLinking.isLinkable(held)) {
            ArchiveSchematicannonLink.get(schematicannon).ifPresent(networkId -> {
                if (!level.isClientSide) {
                NetworkLinking.assignFrequencyToInventory(player, networkId);
                }
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                event.setCanceled(true);
            });
        }
    }

    @SubscribeEvent
    public static void copyLinkFromPlacedSchematicannonItem(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!AllBlocks.SCHEMATICANNON.has(event.getPlacedBlock())) {
            return;
        }
        BlockEntity blockEntity = event.getLevel().getBlockEntity(event.getPos());
        if (!(blockEntity instanceof SchematicannonBlockEntity schematicannon)) {
            return;
        }
        NetworkLink.get(player.getMainHandItem())
                .or(() -> NetworkLink.get(player.getOffhandItem()))
                .ifPresent(networkId -> ArchiveSchematicannonLink.set(schematicannon, networkId));
    }
}
