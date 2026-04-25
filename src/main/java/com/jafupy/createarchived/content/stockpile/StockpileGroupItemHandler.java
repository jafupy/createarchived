package com.jafupy.createarchived.content.stockpile;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.jafupy.createarchived.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

public class StockpileGroupItemHandler implements IItemHandler {
    private final StockpileBlockEntity origin;

    public StockpileGroupItemHandler(StockpileBlockEntity origin) {
        this.origin = origin;
    }

    @Override
    public int getSlots() {
        return resolveGroup().size() * StockpileBlockEntity.STACKS_PER_BLOCK;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        StockpileBlockEntity stockpile = stockpileForSlot(slot);
        if (stockpile == null || stockpile.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int offset = slot % StockpileBlockEntity.STACKS_PER_BLOCK;
        int available = stockpile.getStoredCount() - offset * stockpile.getStoredStack().getMaxStackSize();
        if (available <= 0) {
            return ItemStack.EMPTY;
        }
        return stockpile.getStoredStack().copyWithCount(Math.min(available, stockpile.getStoredStack().getMaxStackSize()));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int remaining = stack.getCount();
        for (StockpileBlockEntity stockpile : resolveGroup()) {
            if (stockpile.isEmpty() || !ItemStack.isSameItemSameComponents(stockpile.getStoredStack(), stack)) {
                continue;
            }
            remaining -= stockpile.insert(stack, remaining, simulate);
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
        }
        for (StockpileBlockEntity stockpile : resolveGroup()) {
            if (!stockpile.isEmpty()) {
                continue;
            }
            remaining -= stockpile.insert(stack, remaining, simulate);
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
        }
        return stack.copyWithCount(remaining);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        StockpileBlockEntity stockpile = stockpileForSlot(slot);
        if (stockpile == null) {
            return ItemStack.EMPTY;
        }
        return stockpile.extract(amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        StockpileBlockEntity stockpile = stockpileForSlot(slot);
        return stockpile == null || stockpile.isEmpty() ? 64 : stockpile.getStoredStack().getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        StockpileBlockEntity stockpile = stockpileForSlot(slot);
        return stockpile != null && stockpile.canStore(stack);
    }

    private StockpileBlockEntity stockpileForSlot(int slot) {
        if (slot < 0) {
            return null;
        }
        List<StockpileBlockEntity> group = resolveGroup();
        int index = slot / StockpileBlockEntity.STACKS_PER_BLOCK;
        return index >= 0 && index < group.size() ? group.get(index) : null;
    }

    private List<StockpileBlockEntity> resolveGroup() {
        Level level = origin.getLevel();
        if (level == null) {
            return List.of(origin);
        }
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<StockpileBlockEntity> result = new ArrayList<>();
        queue.add(origin.getBlockPos());
        visited.add(origin.getBlockPos());
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            if (!(level.getBlockEntity(pos) instanceof StockpileBlockEntity stockpile)) {
                continue;
            }
            result.add(stockpile);
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (!visited.add(next) || !level.getBlockState(next).is(ModBlocks.STOCKPILE.get())) {
                    continue;
                }
                queue.add(next);
            }
        }
        result.sort(Comparator.comparing(StockpileBlockEntity::getBlockPos));
        return result;
    }
}
