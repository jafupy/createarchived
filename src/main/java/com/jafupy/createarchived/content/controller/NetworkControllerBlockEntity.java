package com.jafupy.createarchived.content.controller;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;

import com.jafupy.createarchived.content.ArchiveLink;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.NetworkLink;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public class NetworkControllerBlockEntity extends KineticBlockEntity implements ArchiveLink {
    private static final int BASE_STRESS = 16;
    private static final Map<UUID, NetworkControllerBlockEntity> LOADED_CONTROLLERS = new ConcurrentHashMap<>();

    private UUID networkId = UUID.randomUUID();
    private float archiveStressImpact = BASE_STRESS;
    public LogisticallyLinkedBehaviour behaviour;

    public NetworkControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NETWORK_CONTROLLER.get(), pos, state);
    }

    public UUID getNetworkId() {
        return archiveNetworkId();
    }

    @Override
    public UUID archiveNetworkId() {
        return behaviour == null ? networkId : behaviour.freqId;
    }

    @Override
    public void setArchiveNetworkId(UUID networkId) {
        setNetworkId(networkId);
    }

    public void setNetworkId(UUID networkId) {
        LOADED_CONTROLLERS.remove(archiveNetworkId(), this);
        this.networkId = networkId;
        if (behaviour != null) {
            behaviour.freqId = networkId;
        }
        setChanged();
    }

    public static boolean isNetworkOnline(UUID networkId) {
        NetworkControllerBlockEntity controller = LOADED_CONTROLLERS.get(networkId);
        return controller != null && controller.isOnline();
    }

    public boolean isOnline() {
        return getSpeed() != 0 && !isOverStressed();
    }

    public Component status() {
        return Component.translatable(isOnline() ? "createarchived.network.online" : "createarchived.network.offline", archiveNetworkId().toString());
    }

    @Override
    public void tick() {
        super.tick();
        if (source != null && !source.equals(worldPosition.below())) {
            removeSource();
            detachKinetics();
            updateSpeed = true;
        }
        UUID id = archiveNetworkId();
        LOADED_CONTROLLERS.put(id, this);
        if (level instanceof ServerLevel serverLevel) {
            ArchiveNetworkSavedData data = ArchiveNetworkSavedData.get(serverLevel);
            data.getOrCreate(id);
            data.tickThroughput();
            updateArchiveStressImpact(data, id);
        }
    }

    private void updateArchiveStressImpact(ArchiveNetworkSavedData data, UUID id) {
        float updatedStressImpact = calculateArchiveStressUsage(data, id);
        float memberStressImpact = getRpmCompensatedStressImpact(updatedStressImpact);
        boolean usageChanged = Math.abs(updatedStressImpact - archiveStressImpact) >= 0.001f;
        boolean networkImpactChanged = Math.abs(memberStressImpact - lastStressApplied) >= 0.001f;
        if (!usageChanged && !networkImpactChanged) {
            return;
        }
        archiveStressImpact = updatedStressImpact;
        lastStressApplied = memberStressImpact;
        if (hasNetwork()) {
            getOrCreateNetwork().updateStressFor(this, memberStressImpact);
        }
        setChanged();
        if (usageChanged) {
            sendData();
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (level instanceof ServerLevel serverLevel) {
            updateArchiveStressImpact(ArchiveNetworkSavedData.get(serverLevel), archiveNetworkId());
        }
    }

    @Override
    public void remove() {
        LOADED_CONTROLLERS.remove(archiveNetworkId(), this);
        super.remove();
    }

    @Override
    public float calculateStressApplied() {
        if (level instanceof ServerLevel serverLevel) {
            archiveStressImpact = calculateArchiveStressUsage(ArchiveNetworkSavedData.get(serverLevel), archiveNetworkId());
        }
        float memberStressImpact = getRpmCompensatedStressImpact(archiveStressImpact);
        lastStressApplied = memberStressImpact;
        return memberStressImpact;
    }

    private float calculateArchiveStressUsage(ArchiveNetworkSavedData data, UUID id) {
        int typeBuckets = data.uniqueTypes(id);
        long itemBuckets = data.totalItems(id) / 1024;
        int throughputBuckets = data.recentItemsPerMinute(id) / 64;
        long weighted = typeBuckets + 15L * itemBuckets + 12L * throughputBuckets;
        return BASE_STRESS + (float) Math.ceil(weighted / 28.0);
    }

    private float getRpmCompensatedStressImpact(float desiredStressUsage) {
        float speed = Math.abs(getTheoreticalSpeed());
        if (speed < 0.001f) {
            return desiredStressUsage;
        }
        return desiredStressUsage / speed;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(behaviour = new LogisticallyLinkedBehaviour(this, false));
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        UUID id = archiveNetworkId();
        tag.putUUID("NetworkId", id);
        tag.putUUID(NetworkLink.KEY, id);
        tag.putUUID(NetworkLink.CREATE_FREQ_KEY, id);
        tag.putFloat("ArchiveStressImpact", archiveStressImpact);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.hasUUID("NetworkId")) {
            setNetworkId(tag.getUUID("NetworkId"));
        }
        NetworkLink.read(tag).ifPresent(this::setNetworkId);
        if (tag.contains("ArchiveStressImpact")) {
            archiveStressImpact = tag.getFloat("ArchiveStressImpact");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
