package com.jafupy.createarchived.content.reader;

import java.util.List;

import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData.ArchiveEntry;
import com.simibubi.create.content.logistics.BigItemStack;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public class ReadOnlyArchiveItemHandler implements IItemHandler {
    private final ArchiveReaderBlockEntity reader;
    private final int slots;

    public ReadOnlyArchiveItemHandler(ArchiveReaderBlockEntity reader, int slots) {
        this.reader = reader;
        this.slots = slots;
    }

    @Override
    public int getSlots() {
        return slots;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= slots || !(reader.getLevel() instanceof ServerLevel serverLevel)) {
            return ItemStack.EMPTY;
        }
        List<ArchiveEntry> entries = ArchiveNetworkSavedData.get(serverLevel).list(reader.archiveNetworkId());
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
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return BigItemStack.INF;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
