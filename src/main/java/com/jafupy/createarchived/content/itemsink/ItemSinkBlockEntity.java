package com.jafupy.createarchived.content.itemsink;

import com.jafupy.createarchived.registry.ModBlockEntities;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

public class ItemSinkBlockEntity extends BlockEntity {
    private static final String OUTPUT_KEY = "Output";
    private static final String PENDING_ITEMS_KEY = "PendingItems";

    public static final int ITEMS_PER_NUGGET = 7;

    private final IItemHandler inputHandler = new InputHandler();
    private final IItemHandler outputHandler = new OutputHandler();
    private final IItemHandler combinedHandler = new CombinedHandler();

    private ItemStack output = ItemStack.EMPTY;
    private int pendingItems;

    public ItemSinkBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.ITEM_SINK.get(), pos, blockState);
    }

    public IItemHandler getItemHandler(Direction side) {
        if (side == Direction.DOWN) {
            return outputHandler;
        }
        if (side == null) {
            return combinedHandler;
        }
        return inputHandler;
    }

    public ItemStack getOutput() {
        return output;
    }

    public int getPendingItems() {
        return pendingItems;
    }

    public int insertItems(ItemStack stack, int amount, boolean simulate) {
        if (stack.isEmpty() || amount <= 0) {
            return 0;
        }
        int maxOutputCount = xpNugget().getMaxStackSize();
        int outputCount = output.isEmpty() ? 0 : output.getCount();
        int outputRoom = Math.max(0, maxOutputCount - outputCount);
        int maxAccepted = Math.max(0, outputRoom * ITEMS_PER_NUGGET + (ITEMS_PER_NUGGET - 1 - pendingItems));
        int inserted = Math.min(amount, maxAccepted);
        if (inserted <= 0) {
            return 0;
        }
        if (!simulate) {
            int totalItems = pendingItems + inserted;
            int nuggetsCreated = totalItems / ITEMS_PER_NUGGET;
            pendingItems = totalItems % ITEMS_PER_NUGGET;
            if (nuggetsCreated > 0) {
                if (output.isEmpty()) {
                    output = xpNugget();
                }
                output.grow(nuggetsCreated);
            }
            contentsChanged();
        }
        return inserted;
    }

    public ItemStack extractOutput(int amount, boolean simulate) {
        if (output.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int extracted = Math.min(amount, output.getCount());
        ItemStack result = output.copyWithCount(extracted);
        if (!simulate) {
            output.shrink(extracted);
            if (output.isEmpty()) {
                output = ItemStack.EMPTY;
            }
            contentsChanged();
        }
        return result;
    }

    private void contentsChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private static ItemStack xpNugget() {
        return AllItems.EXP_NUGGET.asStack();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!output.isEmpty()) {
            tag.put(OUTPUT_KEY, output.save(registries));
        }
        if (pendingItems > 0) {
            tag.putInt(PENDING_ITEMS_KEY, pendingItems);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        output = ItemStack.parse(registries, tag.get(OUTPUT_KEY)).orElse(ItemStack.EMPTY);
        pendingItems = Math.max(0, Math.min(ITEMS_PER_NUGGET - 1, tag.getInt(PENDING_ITEMS_KEY)));
    }

    private class InputHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty()) {
                return stack;
            }
            int inserted = insertItems(stack, stack.getCount(), simulate);
            return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && !stack.isEmpty();
        }
    }

    private class OutputHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? output.copy() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? extractOutput(amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return xpNugget().getMaxStackSize();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    private class CombinedHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot == 1) {
                return output.copy();
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0) {
                return stack;
            }
            int inserted = insertItems(stack, stack.getCount(), simulate);
            return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1) {
                return ItemStack.EMPTY;
            }
            return extractOutput(amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 1 ? xpNugget().getMaxStackSize() : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && !stack.isEmpty();
        }
    }
}
