package com.jafupy.createarchived.content.schematicannon;

import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.storage.NetworkLink;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

public class ArchiveSchematicannonLink {
    private static final String DATA_KEY = "CreateArchived";

    public static Optional<UUID> get(BlockEntity blockEntity) {
        CompoundTag data = blockEntity.getPersistentData().getCompound(DATA_KEY);
        return NetworkLink.read(data);
    }

    public static void set(BlockEntity blockEntity, UUID networkId) {
        blockEntity.getPersistentData().put(DATA_KEY, NetworkLink.save(networkId));
        blockEntity.setChanged();
        if (blockEntity.getLevel() != null) {
            blockEntity.getLevel().sendBlockUpdated(blockEntity.getBlockPos(), blockEntity.getBlockState(),
                    blockEntity.getBlockState(), 3);
        }
    }
}
