package com.jafupy.createarchived.content.gauge;

import java.util.EnumMap;
import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.content.ArchiveLink;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData.ArchiveEntry;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class ArchiveGaugeBlockEntity extends FactoryPanelBlockEntity implements ArchiveLink {
    private final EnumMap<PanelSlot, ArchiveGaugePanelData> archivePanels = new EnumMap<>(PanelSlot.class);

    public ArchiveGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCHIVE_GAUGE.get(), pos, state);
        for (PanelSlot slot : PanelSlot.values()) {
            archivePanels.put(slot, new ArchiveGaugePanelData());
        }
    }

    @Override
    public UUID archiveNetworkId() {
        return getNetworkId().orElseGet(() -> {
            UUID id = UUID.randomUUID();
            setArchiveNetworkId(id);
            return id;
        });
    }

    @Override
    public void setArchiveNetworkId(UUID networkId) {
        panels.values().stream()
                .filter(FactoryPanelBehaviour::isActive)
                .forEach(panel -> panel.setNetwork(networkId));
        setChanged();
    }

    public Optional<UUID> getNetworkId() {
        return panels.values().stream()
                .filter(FactoryPanelBehaviour::isActive)
                .map(panel -> panel.network)
                .findFirst();
    }

    @Override
    public boolean addPanel(PanelSlot slot, UUID network) {
        boolean added = super.addPanel(slot, network == null ? UUID.randomUUID() : network);
        if (added) {
            archivePanels.get(slot).resetFilter();
            panels.get(slot).setFilter(ItemStack.EMPTY);
        }
        return added;
    }

    @Override
    public boolean removePanel(PanelSlot slot) {
        boolean removed = super.removePanel(slot);
        if (removed) {
            archivePanels.get(slot).resetFilter();
            updatePowered();
        }
        return removed;
    }

    public void setFilter(PanelSlot slot, ItemStack stack) {
        FactoryPanelBehaviour behaviour = panels.get(slot);
        if (behaviour == null || !behaviour.isActive() || stack.isEmpty()) {
            return;
        }
        ArchiveGaugePanelData panel = archivePanels.get(slot);
        panel.filter = stack.copyWithCount(1);
        panel.targetAmount = Math.max(1, stack.getMaxStackSize());
        behaviour.setFilter(panel.filter);
        updatePanel(slot);
        notifyUpdate();
    }

    public void clearFilter(PanelSlot slot) {
        FactoryPanelBehaviour behaviour = panels.get(slot);
        if (behaviour == null || !behaviour.isActive()) {
            return;
        }
        archivePanels.get(slot).resetFilter();
        behaviour.setFilter(ItemStack.EMPTY);
        behaviour.count = 0;
        updatePowered();
        notifyUpdate();
    }

    public Component status(PanelSlot slot) {
        FactoryPanelBehaviour behaviour = panels.get(slot);
        ArchiveGaugePanelData panel = archivePanels.get(slot);
        if (behaviour == null || !behaviour.isActive() || panel.filter.isEmpty()) {
            return Component.translatable("createarchived.archive_gauge.no_filter");
        }
        return Component.translatable("createarchived.archive_gauge.status", panel.filter.getHoverName(),
                panel.lastCount, panel.targetAmount);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide) {
            for (PanelSlot slot : PanelSlot.values()) {
                updatePanel(slot);
            }
            updatePowered();
        }
    }

    private void updatePanel(PanelSlot slot) {
        FactoryPanelBehaviour behaviour = panels.get(slot);
        ArchiveGaugePanelData panel = archivePanels.get(slot);
        panel.lastCount = 0;
        if (behaviour != null) {
            behaviour.count = 0;
        }
        if (!(level instanceof ServerLevel serverLevel) || behaviour == null || !behaviour.isActive()
                || panel.filter.isEmpty()) {
            return;
        }
        for (ArchiveEntry entry : ArchiveNetworkSavedData.get(serverLevel).list(behaviour.network)) {
            if (ItemStack.isSameItemSameComponents(entry.stack(), panel.filter)) {
                panel.lastCount = entry.count();
                break;
            }
        }
        behaviour.count = panel.lastCount >= panel.targetAmount ? 1 : 0;
    }

    private void updatePowered() {
        boolean powered = false;
        for (PanelSlot slot : PanelSlot.values()) {
            FactoryPanelBehaviour behaviour = panels.get(slot);
            ArchiveGaugePanelData panel = archivePanels.get(slot);
            if (behaviour != null && behaviour.isActive() && !panel.filter.isEmpty()
                    && panel.lastCount >= panel.targetAmount) {
                powered = true;
                break;
            }
        }
        if (getBlockState().getOptionalValue(BlockStateProperties.POWERED).orElse(false) == powered) {
            return;
        }
        level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.POWERED, powered),
                Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        CompoundTag panelsTag = new CompoundTag();
        for (PanelSlot slot : PanelSlot.values()) {
            panelsTag.put(slot.getSerializedName(), archivePanels.get(slot).write(registries));
        }
        tag.put("ArchivePanels", panelsTag);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        CompoundTag panelsTag = tag.getCompound("ArchivePanels");
        for (PanelSlot slot : PanelSlot.values()) {
            archivePanels.get(slot).read(panelsTag.getCompound(slot.getSerializedName()), registries);
            FactoryPanelBehaviour behaviour = panels.get(slot);
            if (behaviour != null && !archivePanels.get(slot).filter.isEmpty()) {
                behaviour.setFilter(archivePanels.get(slot).filter);
            }
        }
    }

    private static class ArchiveGaugePanelData {
        public ItemStack filter = ItemStack.EMPTY;
        public int targetAmount = 64;
        public long lastCount;

        void resetFilter() {
            filter = ItemStack.EMPTY;
            targetAmount = 64;
            lastCount = 0;
        }

        CompoundTag write(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            if (!filter.isEmpty()) {
                tag.put("Filter", filter.save(registries));
            }
            tag.putInt("TargetAmount", targetAmount);
            tag.putLong("LastCount", lastCount);
            return tag;
        }

        void read(CompoundTag tag, HolderLookup.Provider registries) {
            filter = ItemStack.parseOptional(registries, tag.getCompound("Filter"));
            targetAmount = Math.max(1, tag.getInt("TargetAmount"));
            lastCount = tag.getLong("LastCount");
        }
    }
}
