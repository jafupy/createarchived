package com.jafupy.createarchived.content.accessor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class AccessorPins {
    public static final int PIN_COUNT = 8;
    private static final String PINS_KEY = "ArchivePins";
    private static final String STACK_KEY = "Stack";

    public static List<ItemStack> get(ItemStack accessor, HolderLookup.Provider registries) {
        List<ItemStack> pins = emptyPins();
        CustomData customData = accessor.get(DataComponents.CUSTOM_DATA);
        if (customData == null || !customData.contains(PINS_KEY)) {
            return pins;
        }

        ListTag tag = customData.copyTag().getList(PINS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(PIN_COUNT, tag.size()); i++) {
            CompoundTag entry = tag.getCompound(i);
            int pinSlot = i;
            ItemStack.parse(registries, entry.get(STACK_KEY))
                    .filter(stack -> !stack.isEmpty())
                    .ifPresent(stack -> pins.set(pinSlot, stack.copyWithCount(1)));
        }
        return pins;
    }

    public static ItemStack get(ItemStack accessor, HolderLookup.Provider registries, int pinSlot) {
        if (pinSlot < 0 || pinSlot >= PIN_COUNT) {
            return ItemStack.EMPTY;
        }
        return get(accessor, registries).get(pinSlot);
    }

    public static void toggle(ItemStack accessor, HolderLookup.Provider registries, ItemStack filter) {
        if (accessor.isEmpty() || filter.isEmpty()) {
            return;
        }

        List<ItemStack> pins = get(accessor, registries);
        ItemStack normalized = filter.copyWithCount(1);
        for (int i = 0; i < pins.size(); i++) {
            if (ItemStack.isSameItemSameComponents(pins.get(i), normalized)) {
                pins.set(i, ItemStack.EMPTY);
                set(accessor, registries, pins);
                return;
            }
        }

        for (int i = 0; i < pins.size(); i++) {
            if (pins.get(i).isEmpty()) {
                pins.set(i, normalized);
                set(accessor, registries, pins);
                return;
            }
        }

        pins.set(0, normalized);
        set(accessor, registries, pins);
    }

    public static void set(ItemStack accessor, HolderLookup.Provider registries, List<ItemStack> pins) {
        CompoundTag root = accessor.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        ListTag list = new ListTag();
        for (int i = 0; i < PIN_COUNT; i++) {
            ItemStack stack = i < pins.size() ? pins.get(i) : ItemStack.EMPTY;
            CompoundTag entry = new CompoundTag();
            if (!stack.isEmpty()) {
                entry.put(STACK_KEY, stack.copyWithCount(1).save(registries));
            }
            list.add(entry);
        }
        root.put(PINS_KEY, list);
        accessor.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static List<ItemStack> emptyPins() {
        List<ItemStack> pins = new ArrayList<>(PIN_COUNT);
        for (int i = 0; i < PIN_COUNT; i++) {
            pins.add(ItemStack.EMPTY);
        }
        return pins;
    }
}
