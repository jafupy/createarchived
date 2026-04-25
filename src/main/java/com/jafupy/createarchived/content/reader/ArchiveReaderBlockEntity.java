package com.jafupy.createarchived.content.reader;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.content.ArchiveLink;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class ArchiveReaderBlockEntity extends SmartBlockEntity implements ArchiveLink {
    public ArchiveStockLinkBehaviour behaviour;
    private ReadOnlyArchiveItemHandler itemHandler;

    public ArchiveReaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCHIVE_READER.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(behaviour = new ArchiveStockLinkBehaviour(this));
        itemHandler = new ReadOnlyArchiveItemHandler(this, 81);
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

    public Optional<UUID> getNetworkId() {
        return behaviour == null ? Optional.empty() : Optional.of(behaviour.freqId);
    }

    public ReadOnlyArchiveItemHandler getItemHandler() {
        return itemHandler;
    }
}
