package com.jafupy.createarchived.content.accessor;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.registry.ModItems;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.NetworkLink;
import com.jafupy.createarchived.content.uplink.NetworkUplinkBlockEntity;
import com.jafupy.createarchived.network.ArchiveToolboxContentsPacket;
import com.jafupy.createarchived.content.accessor.ArchiveSelectionEntry;
import com.jafupy.createarchived.network.ArchiveSyncDataPacket;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class ArchiveAccessorLinks {
    private static final int LINKED_TARGET_ITEMS = 32;
    private static final int VALIDATION_TIMER = 20;
    private static final String DATA_KEY = "CreateArchivedData";
    private static final String ACCESSOR_SLOT_KEY = "AccessorSlot";
    private static final String NETWORK_KEY = "Network";
    private static final String STACK_KEY = "Stack";
    private static final String RECENT_ACCESS_KEY = "RecentAccess";
    private static final String TIME_KEY = "Time";

    public static Optional<AccessorRef> findFirstBoundAccessor(Inventory inventory) {
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (stack.is(ModItems.ACCESSOR.get()) && NetworkLink.get(stack).isPresent()) {
                return Optional.of(new AccessorRef(i, stack));
            }
        }
        ItemStack offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
        if (offhand.is(ModItems.ACCESSOR.get()) && NetworkLink.get(offhand).isPresent()) {
            return Optional.of(new AccessorRef(Inventory.SLOT_OFFHAND, offhand));
        }
        return Optional.empty();
    }

    public static ItemStack getInventoryItem(Inventory inventory, int slot) {
        if (slot == Inventory.SLOT_OFFHAND) {
            return inventory.getItem(Inventory.SLOT_OFFHAND);
        }
        if (slot < 0 || slot >= inventory.items.size()) {
            return ItemStack.EMPTY;
        }
        return inventory.items.get(slot);
    }

    public static boolean equip(ServerPlayer player, int accessorSlot, int hotbarSlot, ItemStack selectedStack) {
        if (!Inventory.isHotbarSlot(hotbarSlot) || selectedStack.isEmpty()) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }

        ItemStack accessor = getInventoryItem(player.getInventory(), accessorSlot);
        if (!accessor.is(ModItems.ACCESSOR.get())) {
            return false;
        }
        UUID networkId = NetworkLink.get(accessor).orElse(null);
        if (networkId == null || !NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)) {
            return false;
        }

        ItemStack filter = selectedStack.copyWithCount(1);

        ItemStack current = player.getInventory().getItem(hotbarSlot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, filter)) {
            int deposited = ArchiveNetworkSavedData.get(level).insert(networkId, current, current.getCount());
            ItemStack remainder = current.copyWithCount(current.getCount() - deposited);
            if (!remainder.isEmpty() && !player.getInventory().add(remainder)) {
                // Can't fit remainder in inventory - abort before touching the slot
                if (deposited > 0) {
                    ArchiveNetworkSavedData.get(level).extract(networkId, current, deposited);
                }
                return false;
            }
            player.getInventory().setItem(hotbarSlot, ItemStack.EMPTY);
        }

        CompoundTag slotData = new CompoundTag();
        slotData.putInt(ACCESSOR_SLOT_KEY, accessorSlot);
        slotData.putUUID(NETWORK_KEY, networkId);
        slotData.put(STACK_KEY, filter.copyWithCount(1).save(player.registryAccess()));
        linkedData(player).put(String.valueOf(hotbarSlot), slotData);
        rebalanceLinkedSlot(player, level, networkId, hotbarSlot, filter);
        sync(player);
        return true;
    }

    public static boolean equipPinned(ServerPlayer player, int accessorSlot, int pinSlot, int hotbarSlot) {
        if (pinSlot < 0 || pinSlot >= AccessorPins.PIN_COUNT) {
            return false;
        }
        ItemStack accessor = getInventoryItem(player.getInventory(), accessorSlot);
        if (!accessor.is(ModItems.ACCESSOR.get())) {
            return false;
        }
        ItemStack filter = AccessorPins.get(accessor, player.registryAccess(), pinSlot);
        if (filter.isEmpty()) {
            return false;
        }
        return equip(player, accessorSlot, hotbarSlot, filter);
    }

    public static void unlink(ServerPlayer player, int hotbarSlot) {
        if (!(player.level() instanceof ServerLevel level)) {
            linkedData(player).remove(String.valueOf(hotbarSlot));
            sync(player);
            return;
        }
        CompoundTag link = linkedData(player).getCompound(String.valueOf(hotbarSlot));
        UUID networkId = link.hasUUID(NETWORK_KEY) ? link.getUUID(NETWORK_KEY) : null;
        if (networkId != null && NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)) {
            ItemStack hotbar = player.getInventory().getItem(hotbarSlot);
            if (!hotbar.isEmpty()) {
                int deposited = ArchiveNetworkSavedData.get(level).insert(networkId, hotbar, hotbar.getCount());
                if (deposited > 0) {
                    player.getInventory().setItem(hotbarSlot, hotbar.copyWithCount(hotbar.getCount() - deposited));
                }
            }
        }
        linkedData(player).remove(String.valueOf(hotbarSlot));
        sync(player);
    }

    public static void serverTick(ServerPlayer player) {
        if (player.tickCount % VALIDATION_TIMER != 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag data = linkedData(player);
        boolean changed = false;
        HolderLookup.Provider registries = player.registryAccess();

        for (int hotbarSlot = 0; hotbarSlot < Inventory.getSelectionSize(); hotbarSlot++) {
            String key = String.valueOf(hotbarSlot);
            if (!data.contains(key)) {
                continue;
            }
            CompoundTag link = data.getCompound(key);
            int accessorSlot = link.getInt(ACCESSOR_SLOT_KEY);
            ItemStack accessor = getInventoryItem(player.getInventory(), accessorSlot);
            UUID networkId = link.hasUUID(NETWORK_KEY) ? link.getUUID(NETWORK_KEY) : null;
            if (!accessor.is(ModItems.ACCESSOR.get()) || networkId == null || !NetworkLink.get(accessor).filter(networkId::equals).isPresent()
                    || !NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)) {
                data.remove(key);
                changed = true;
                continue;
            }

            ItemStack filter = ItemStack.parse(registries, link.get(STACK_KEY)).orElse(ItemStack.EMPTY);
            if (filter.isEmpty()) {
                data.remove(key);
                changed = true;
                continue;
            }

            ItemStack hotbar = player.getInventory().getItem(hotbarSlot);
            if (!hotbar.isEmpty() && !ItemStack.isSameItemSameComponents(hotbar, filter)) {
                data.remove(key);
                changed = true;
                continue;
            }

            rebalanceLinkedSlot(player, level, networkId, hotbarSlot, filter);
        }

        if (changed) {
            sync(player);
        } else if (!data.isEmpty() && player.tickCount % (VALIDATION_TIMER * 2) == 0) {
            sync(player);
        }
    }

    public static void sendSelectionScreen(ServerPlayer player, int accessorSlot, int hotbarSlot) {
        if (!(player.level() instanceof ServerLevel level) || !Inventory.isHotbarSlot(hotbarSlot)) {
            return;
        }

        ItemStack accessor = getInventoryItem(player.getInventory(), accessorSlot);
        if (!accessor.is(ModItems.ACCESSOR.get())) {
            return;
        }
        UUID networkId = NetworkLink.get(accessor).orElse(null);
        if (networkId == null || !NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)) {
            return;
        }

        List<ArchiveSelectionEntry> entries = ArchiveNetworkSavedData.get(level).list(networkId).stream()
                .map(entry -> new ArchiveSelectionEntry(entry.stack(), entry.count(), getLastAccess(player, entry.stack())))
                .sorted(Comparator.comparingLong(ArchiveSelectionEntry::lastAccess).reversed()
                        .thenComparing(Comparator.comparingLong(ArchiveSelectionEntry::count).reversed())
                        .thenComparing(entry -> entry.stack().getHoverName().getString()))
                .toList();

        PacketDistributor.sendToPlayer(player,
                new ArchiveToolboxContentsPacket(accessorSlot, hotbarSlot, linkedData(player).contains(String.valueOf(hotbarSlot)),
                        entries));
    }

    public static void recordAccess(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        CompoundTag root = linkedData(player);
        if (!root.contains(RECENT_ACCESS_KEY, Tag.TAG_LIST)) {
            root.put(RECENT_ACCESS_KEY, new ListTag());
        }
        ListTag recent = root.getList(RECENT_ACCESS_KEY, Tag.TAG_COMPOUND);
        CompoundTag updated = new CompoundTag();
        updated.put(STACK_KEY, stack.copyWithCount(1).save(player.registryAccess()));
        updated.putLong(TIME_KEY, player.level().getGameTime());

        for (int i = 0; i < recent.size(); i++) {
            CompoundTag existing = recent.getCompound(i);
            ItemStack existingStack = ItemStack.parse(player.registryAccess(), existing.get(STACK_KEY)).orElse(ItemStack.EMPTY);
            if (ItemStack.isSameItemSameComponents(existingStack, stack)) {
                recent.set(i, updated);
                trimRecent(recent);
                return;
            }
        }
        recent.addFirst(updated);
        trimRecent(recent);
    }

    private static long getLastAccess(ServerPlayer player, ItemStack stack) {
        CompoundTag root = linkedData(player);
        if (!root.contains(RECENT_ACCESS_KEY, Tag.TAG_LIST)) {
            return 0;
        }
        ListTag recent = root.getList(RECENT_ACCESS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < recent.size(); i++) {
            CompoundTag existing = recent.getCompound(i);
            ItemStack existingStack = ItemStack.parse(player.registryAccess(), existing.get(STACK_KEY)).orElse(ItemStack.EMPTY);
            if (ItemStack.isSameItemSameComponents(existingStack, stack)) {
                return existing.getLong(TIME_KEY);
            }
        }
        return 0;
    }

    private static void trimRecent(ListTag recent) {
        while (recent.size() > 256) {
            recent.removeLast();
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ArchiveSyncDataPacket(linkedData(player).copy()));
    }

    private static CompoundTag linkedData(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY)) {
            root.put(DATA_KEY, new CompoundTag());
        }
        return root.getCompound(DATA_KEY);
    }

    private static void rebalanceLinkedSlot(ServerPlayer player, ServerLevel level, UUID networkId, int hotbarSlot,
            ItemStack filter) {
        ItemStack hotbar = player.getInventory().getItem(hotbarSlot);
        int target = Math.min(filter.getMaxStackSize(), LINKED_TARGET_ITEMS);

        int count = hotbar.getCount();
        if (count < target) {
            int amountToReplenish = target - count;
            ItemStack extracted = ArchiveNetworkSavedData.get(level).extract(networkId, filter, amountToReplenish);
            if (!extracted.isEmpty()) {
                ItemStack template = hotbar.isEmpty() ? extracted : hotbar;
                player.getInventory().setItem(hotbarSlot, template.copyWithCount(count + extracted.getCount()));
                recordAccess(player, filter);
            }
        }

        hotbar = player.getInventory().getItem(hotbarSlot);
        count = hotbar.getCount();
        if (count > target) {
            int amountToDeposit = count - target;
            int deposited = ArchiveNetworkSavedData.get(level).insert(networkId, hotbar, amountToDeposit);
            if (deposited > 0) {
                player.getInventory().setItem(hotbarSlot, hotbar.copyWithCount(count - deposited));
                recordAccess(player, filter);
            }
        }

        player.getInventory().setChanged();
    }

    public record AccessorRef(int slot, ItemStack stack) {
    }
}
