package com.jafupy.createarchived.content.schematicannon;

import java.util.List;
import java.util.UUID;

import com.jafupy.createarchived.content.uplink.NetworkUplinkBlockEntity;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData.ArchiveEntry;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public class ArchiveSchematicannonItemHandler implements IItemHandler {
    private final SchematicannonBlockEntity schematicannon;

    public ArchiveSchematicannonItemHandler(SchematicannonBlockEntity schematicannon) {
        this.schematicannon = schematicannon;
    }

    @Override
    public int getSlots() {
        return 81;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        UUID networkId = networkId();
        if (networkId == null || slot < 0 || slot >= getSlots() || !(schematicannon.getLevel() instanceof ServerLevel serverLevel)
                || !NetworkUplinkBlockEntity.isNetworkOnline(serverLevel, networkId)) {
            return ItemStack.EMPTY;
        }
        List<ArchiveEntry> entries = ArchiveNetworkSavedData.get(serverLevel).list(networkId);
        if (slot >= entries.size()) {
            return ItemStack.EMPTY;
        }
        ArchiveEntry entry = entries.get(slot);
        return entry.stack().copyWithCount((int) Math.min(BigItemStack.INF, entry.count()));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        UUID networkId = networkId();
        if (networkId == null || amount <= 0 || slot < 0 || slot >= getSlots()
                || !(schematicannon.getLevel() instanceof ServerLevel serverLevel)
                || !NetworkUplinkBlockEntity.isNetworkOnline(serverLevel, networkId)) {
            return ItemStack.EMPTY;
        }
        List<ArchiveEntry> entries = ArchiveNetworkSavedData.get(serverLevel).list(networkId);
        if (slot >= entries.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack filter = entries.get(slot).stack();
        return simulate ? filter.copyWithCount(Math.min(amount, (int) Math.min(Integer.MAX_VALUE, entries.get(slot).count())))
                : ArchiveNetworkSavedData.get(serverLevel).extract(networkId, filter, amount);
    }

    @Override
    public int getSlotLimit(int slot) {
        return BigItemStack.INF;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }

    private UUID networkId() {
        return ArchiveSchematicannonLink.get(schematicannon).orElse(null);
    }
}
