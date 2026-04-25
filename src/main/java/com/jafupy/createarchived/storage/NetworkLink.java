package com.jafupy.createarchived.storage;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class NetworkLink {
    public static final String KEY = "ArchiveNetwork";
    public static final String CREATE_FREQ_KEY = "Freq";

    public static Optional<UUID> get(ItemStack stack) {
        CustomData blockEntityData = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (blockEntityData != null) {
            CompoundTag tag = blockEntityData.copyTag();
            if (tag.hasUUID(CREATE_FREQ_KEY)) {
                return Optional.of(tag.getUUID(CREATE_FREQ_KEY));
            }
            if (tag.hasUUID(KEY)) {
                return Optional.of(tag.getUUID(KEY));
            }
        }

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && customData.contains(KEY)) {
            return Optional.of(customData.copyTag().getUUID(KEY));
        }
        return Optional.empty();
    }

    public static void set(ItemStack stack, UUID networkId) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putUUID(CREATE_FREQ_KEY, networkId);
        tag.putUUID(KEY, networkId);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.remove(DataComponents.BLOCK_ENTITY_DATA);
    }

    public static void set(ItemStack stack, UUID networkId, BlockEntityType<?> blockEntityType) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
        tag.putUUID(CREATE_FREQ_KEY, networkId);
        tag.putUUID(KEY, networkId);
        BlockEntity.addEntityType(tag, blockEntityType);
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        stack.remove(DataComponents.CUSTOM_DATA);
    }

    public static CompoundTag save(UUID networkId) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(KEY, networkId);
        tag.putUUID(CREATE_FREQ_KEY, networkId);
        return tag;
    }

    public static Optional<UUID> read(CompoundTag tag) {
        if (tag.hasUUID(CREATE_FREQ_KEY)) {
            return Optional.of(tag.getUUID(CREATE_FREQ_KEY));
        }
        return tag.hasUUID(KEY) ? Optional.of(tag.getUUID(KEY)) : Optional.empty();
    }
}
