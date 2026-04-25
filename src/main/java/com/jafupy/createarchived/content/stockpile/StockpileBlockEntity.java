package com.jafupy.createarchived.content.stockpile;

import com.jafupy.createarchived.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class StockpileBlockEntity extends BlockEntity {
    public static final int STACKS_PER_BLOCK = 32;
    private static final String STORED_STACK_KEY = "StoredStack";
    private static final String STORED_COUNT_KEY = "StoredCount";

    private ItemStack storedStack = ItemStack.EMPTY;
    private int storedCount;

    public StockpileBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STOCKPILE.get(), pos, state);
    }

    public ItemStack getStoredStack() {
        return storedStack;
    }

    public int getStoredCount() {
        return storedCount;
    }

    public int getCapacity() {
        return storedStack.isEmpty() ? 64 * STACKS_PER_BLOCK : storedStack.getMaxStackSize() * STACKS_PER_BLOCK;
    }

    public boolean isEmpty() {
        return storedStack.isEmpty() || storedCount <= 0;
    }

    public boolean canStore(ItemStack stack) {
        return !stack.isEmpty() && (isEmpty() || ItemStack.isSameItemSameComponents(storedStack, stack));
    }

    public int insert(ItemStack stack, int amount, boolean simulate) {
        if (stack.isEmpty() || amount <= 0 || !canStore(stack)) {
            return 0;
        }
        int capacity = isEmpty() ? stack.getMaxStackSize() * STACKS_PER_BLOCK : getCapacity();
        int inserted = Math.min(amount, capacity - storedCount);
        if (inserted <= 0) {
            return 0;
        }
        if (!simulate) {
            if (isEmpty()) {
                storedStack = stack.copyWithCount(1);
            }
            storedCount += inserted;
            contentsChanged();
        }
        return inserted;
    }

    public ItemStack extract(int amount, boolean simulate) {
        if (isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int extracted = Math.min(amount, Math.min(storedCount, storedStack.getMaxStackSize()));
        ItemStack result = storedStack.copyWithCount(extracted);
        if (!simulate) {
            storedCount -= extracted;
            if (storedCount <= 0) {
                storedStack = ItemStack.EMPTY;
                storedCount = 0;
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(saveStoredData(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadStoredData(tag, registries);
    }

    public CompoundTag saveStoredData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!isEmpty()) {
            tag.put(STORED_STACK_KEY, storedStack.save(registries));
            tag.putInt(STORED_COUNT_KEY, storedCount);
        }
        return tag;
    }

    public void loadStoredData(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains(STORED_STACK_KEY) || !tag.contains(STORED_COUNT_KEY)) {
            storedStack = ItemStack.EMPTY;
            storedCount = 0;
            return;
        }
        ItemStack.parse(registries, tag.get(STORED_STACK_KEY))
                .filter(stack -> !stack.isEmpty())
                .ifPresentOrElse(stack -> {
                    storedStack = stack.copyWithCount(1);
                    storedCount = Math.min(tag.getInt(STORED_COUNT_KEY), getCapacity());
                }, () -> {
                    storedStack = ItemStack.EMPTY;
                    storedCount = 0;
                });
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
