package com.jafupy.createarchived.content.reader;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.Nullable;

import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData.ArchiveEntry;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.createmod.catnip.data.Pair;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public class ArchiveStockLinkBehaviour extends LogisticallyLinkedBehaviour {
    public ArchiveStockLinkBehaviour(SmartBlockEntity be) {
        super(be, false);
    }

    @Override
    public InventorySummary getSummary(@Nullable IdentifiedInventory ignoredHandler) {
        if (!(getWorld() instanceof ServerLevel serverLevel)) {
            return InventorySummary.EMPTY;
        }
        InventorySummary summary = new InventorySummary();
        for (ArchiveEntry entry : ArchiveNetworkSavedData.get(serverLevel).list(freqId)) {
            summary.add(entry.stack(), (int) Math.min(BigItemStack.INF, entry.count()));
        }
        if (!summary.getStacks().isEmpty()) {
            summary.contributingLinks = 1;
        }
        return summary;
    }

    @Override
    public Pair<PackagerBlockEntity, PackagingRequest> processRequest(ItemStack stack, int amount, String address,
            int linkIndex, MutableBoolean finalLink, int orderId, @Nullable PackageOrderWithCrafts context,
            @Nullable IdentifiedInventory ignoredHandler) {
        return null;
    }
}
