package com.jafupy.createarchived.content.uplink;

import java.util.List;
import java.util.UUID;

import com.jafupy.createarchived.content.ArchiveLink;
import com.jafupy.createarchived.content.controller.NetworkControllerBlockEntity;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

public class NetworkUplinkBlockEntity extends SmartBlockEntity implements ArchiveLink {
    public LogisticallyLinkedBehaviour behaviour;

    private final InputOnlyItemStackHandler buffer = new InputOnlyItemStackHandler(9) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public NetworkUplinkBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.NETWORK_UPLINK.get(), pos, blockState);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(behaviour = new LogisticallyLinkedBehaviour(this, false));
    }

    @Override
    public UUID archiveNetworkId() {
        return behaviour.freqId;
    }

    @Override
    public void setArchiveNetworkId(UUID networkId) {
        behaviour.freqId = networkId;
        setChanged();
    }

    public java.util.Optional<UUID> getNetworkId() {
        return behaviour == null ? java.util.Optional.empty() : java.util.Optional.of(behaviour.freqId);
    }

    public Component unboundMessage() {
        return Component.translatable("createarchived.network.not_bound");
    }

    public ItemStackHandler getBuffer() {
        return buffer;
    }

    @Override
    public void tick() {
        super.tick();
        tick(level, worldPosition, getBlockState(), this);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NetworkUplinkBlockEntity uplink) {
        UUID networkId = uplink.archiveNetworkId();
        if (!(level instanceof ServerLevel serverLevel) || !isNetworkOnline(serverLevel, networkId)) {
            return;
        }
        ArchiveNetworkSavedData data = ArchiveNetworkSavedData.get(serverLevel);
        for (int slot = 0; slot < uplink.buffer.getSlots(); slot++) {
            ItemStack stack = uplink.buffer.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int inserted = data.insert(networkId, stack, stack.getCount());
            if (inserted > 0) {
                uplink.buffer.drain(slot, inserted);
            }
        }
    }

    public static boolean isNetworkOnline(ServerLevel level, UUID networkId) {
        return NetworkControllerBlockEntity.isNetworkOnline(networkId);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Buffer", buffer.serializeNBT(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Buffer")) {
            buffer.deserializeNBT(registries, tag.getCompound("Buffer"));
        }
    }

    private static class InputOnlyItemStackHandler extends ItemStackHandler {
        private InputOnlyItemStackHandler(int size) {
            super(size);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        private ItemStack drain(int slot, int amount) {
            return super.extractItem(slot, amount, false);
        }
    }
}
