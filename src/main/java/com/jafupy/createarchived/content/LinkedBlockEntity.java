package com.jafupy.createarchived.content;

import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.storage.NetworkLink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class LinkedBlockEntity extends BlockEntity implements ArchiveLink {
    protected UUID networkId;

    protected LinkedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public Optional<UUID> getNetworkId() {
        return Optional.ofNullable(networkId);
    }

    @Override
    public UUID archiveNetworkId() {
        return getOrCreateNetworkId();
    }

    @Override
    public void setArchiveNetworkId(UUID networkId) {
        setNetworkId(networkId);
    }

    public void setNetworkId(UUID networkId) {
        this.networkId = networkId;
        setChanged();
    }

    public UUID getOrCreateNetworkId() {
        if (networkId == null) {
            setNetworkId(UUID.randomUUID());
        }
        return networkId;
    }

    public boolean isBound() {
        return networkId != null;
    }

    public Component unboundMessage() {
        return Component.translatable("createarchived.network.not_bound");
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        CustomData data = componentInput.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data != null) {
            NetworkLink.read(data.copyTag()).ifPresent(this::setNetworkId);
        }
        CustomData blockEntityData = componentInput.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
        if (blockEntityData != null) {
            NetworkLink.read(blockEntityData.copyTag()).ifPresent(this::setNetworkId);
        }
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (networkId != null) {
            CompoundTag tag = NetworkLink.save(networkId);
            BlockEntity.addEntityType(tag, getType());
            components.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (networkId != null) {
            tag.putUUID(NetworkLink.KEY, networkId);
            tag.putUUID(NetworkLink.CREATE_FREQ_KEY, networkId);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        NetworkLink.read(tag).ifPresent(id -> networkId = id);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
