package com.jafupy.createarchived.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

public class ArchiveNetworkSavedData extends SavedData {
    private static final String DATA_NAME = "createarchived_networks";

    private final Map<UUID, ArchiveNetwork> networks = new HashMap<>();

    public static ArchiveNetworkSavedData get(ServerLevel level) {
        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(ArchiveNetworkSavedData::new, ArchiveNetworkSavedData::load), DATA_NAME);
    }

    public static ArchiveNetworkSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ArchiveNetworkSavedData data = new ArchiveNetworkSavedData();
        ListTag networksTag = tag.getList("Networks", Tag.TAG_COMPOUND);
        for (int i = 0; i < networksTag.size(); i++) {
            CompoundTag networkTag = networksTag.getCompound(i);
            ArchiveNetwork network = ArchiveNetwork.load(networkTag, registries);
            data.networks.put(network.id(), network);
        }
        return data;
    }

    public ArchiveNetwork getOrCreate(UUID networkId) {
        ArchiveNetwork network = networks.computeIfAbsent(networkId, ArchiveNetwork::new);
        setDirty();
        return network;
    }

    public Optional<ArchiveNetwork> getNetwork(UUID networkId) {
        return Optional.ofNullable(networks.get(networkId));
    }

    public int insert(UUID networkId, ItemStack stack, int maxAmount) {
        if (stack.isEmpty() || maxAmount <= 0) {
            return 0;
        }
        int inserted = getOrCreate(networkId).insert(stack, maxAmount);
        if (inserted > 0) {
            setDirty();
        }
        return inserted;
    }

    public ItemStack extract(UUID networkId, ItemStack template, int amount) {
        if (template.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ArchiveNetwork network = networks.get(networkId);
        if (network == null) {
            return ItemStack.EMPTY;
        }
        ItemStack extracted = network.extract(template, amount);
        if (!extracted.isEmpty()) {
            setDirty();
        }
        return extracted;
    }

    public List<ArchiveEntry> list(UUID networkId) {
        ArchiveNetwork network = networks.get(networkId);
        if (network == null) {
            return List.of();
        }
        return network.entries()
                .stream()
                .sorted(Comparator.comparing(entry -> entry.stack().getHoverName().getString()))
                .toList();
    }

    public long totalItems(UUID networkId) {
        ArchiveNetwork network = networks.get(networkId);
        return network == null ? 0 : network.totalItems();
    }

    public int uniqueTypes(UUID networkId) {
        ArchiveNetwork network = networks.get(networkId);
        return network == null ? 0 : network.uniqueTypes();
    }

    public int recentItemsPerMinute(UUID networkId) {
        ArchiveNetwork network = networks.get(networkId);
        return network == null ? 0 : network.recentItemsPerMinute();
    }

    public void tickThroughput() {
        networks.values().forEach(ArchiveNetwork::tickThroughput);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag networksTag = new ListTag();
        for (ArchiveNetwork network : networks.values()) {
            networksTag.add(network.save(registries));
        }
        tag.put("Networks", networksTag);
        return tag;
    }

    public record ArchiveEntry(ItemStack stack, long count) {
    }

    public static class ArchiveNetwork {
        private final UUID id;
        private final List<StoredStack> stacks = new ArrayList<>();
        private int throughputThisSecond;
        private final int[] throughputSeconds = new int[60];
        private int throughputCursor;
        private int tickCounter;

        public ArchiveNetwork(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return id;
        }

        public int insert(ItemStack stack, int maxAmount) {
            int amount = Math.min(maxAmount, stack.getCount());
            if (amount <= 0) {
                return 0;
            }
            for (StoredStack stored : stacks) {
                if (ItemStack.isSameItemSameComponents(stored.stack, stack)) {
                    stored.count += amount;
                    throughputThisSecond += amount;
                    return amount;
                }
            }
            stacks.add(new StoredStack(stack.copyWithCount(1), amount));
            throughputThisSecond += amount;
            return amount;
        }

        public ItemStack extract(ItemStack template, int amount) {
            for (int i = 0; i < stacks.size(); i++) {
                StoredStack stored = stacks.get(i);
                if (!ItemStack.isSameItemSameComponents(stored.stack, template)) {
                    continue;
                }
                int extractedAmount = (int) Math.min(amount, Math.min(stored.count, stored.stack.getMaxStackSize()));
                if (extractedAmount <= 0) {
                    return ItemStack.EMPTY;
                }
                stored.count -= extractedAmount;
                if (stored.count <= 0) {
                    stacks.remove(i);
                }
                throughputThisSecond += extractedAmount;
                return stored.stack.copyWithCount(extractedAmount);
            }
            return ItemStack.EMPTY;
        }

        public List<ArchiveEntry> entries() {
            return stacks.stream()
                    .map(stored -> new ArchiveEntry(stored.stack.copyWithCount(1), stored.count))
                    .toList();
        }

        public long totalItems() {
            long total = 0;
            for (StoredStack stored : stacks) {
                total += stored.count;
            }
            return total;
        }

        public int uniqueTypes() {
            return stacks.size();
        }

        public int recentItemsPerMinute() {
            int total = throughputThisSecond;
            for (int amount : throughputSeconds) {
                total += amount;
            }
            return total;
        }

        public void tickThroughput() {
            tickCounter++;
            if (tickCounter < 20) {
                return;
            }
            tickCounter = 0;
            throughputSeconds[throughputCursor] = throughputThisSecond;
            throughputThisSecond = 0;
            throughputCursor = (throughputCursor + 1) % throughputSeconds.length;
        }

        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putInt("ThroughputCursor", throughputCursor);
            tag.putIntArray("ThroughputSeconds", throughputSeconds);
            ListTag stacksTag = new ListTag();
            for (StoredStack stored : stacks) {
                CompoundTag stackTag = new CompoundTag();
                stackTag.put("Stack", stored.stack.save(registries));
                stackTag.putLong("Count", stored.count);
                stacksTag.add(stackTag);
            }
            tag.put("Stacks", stacksTag);
            return tag;
        }

        public static ArchiveNetwork load(CompoundTag tag, HolderLookup.Provider registries) {
            ArchiveNetwork network = new ArchiveNetwork(tag.getUUID("Id"));
            int[] throughput = tag.getIntArray("ThroughputSeconds");
            System.arraycopy(throughput, 0, network.throughputSeconds, 0, Math.min(throughput.length, network.throughputSeconds.length));
            network.throughputCursor = tag.getInt("ThroughputCursor") % network.throughputSeconds.length;

            ListTag stacksTag = tag.getList("Stacks", Tag.TAG_COMPOUND);
            for (int i = 0; i < stacksTag.size(); i++) {
                CompoundTag stackTag = stacksTag.getCompound(i);
                Optional<ItemStack> stack = ItemStack.parse(registries, stackTag.get("Stack"));
                long count = stackTag.getLong("Count");
                stack.filter(itemStack -> !itemStack.isEmpty() && count > 0)
                        .ifPresent(itemStack -> network.stacks.add(new StoredStack(itemStack.copyWithCount(1), count)));
            }
            return network;
        }
    }

    private static class StoredStack {
        private final ItemStack stack;
        private long count;

        private StoredStack(ItemStack stack, long count) {
            this.stack = stack;
            this.count = count;
        }
    }
}
