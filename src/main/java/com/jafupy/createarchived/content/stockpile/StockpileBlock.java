package com.jafupy.createarchived.content.stockpile;

import java.util.List;

import com.google.common.collect.ImmutableList;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

public class StockpileBlock extends HorizontalDirectionalBlock implements IBE<StockpileBlockEntity> {
    public static final MapCodec<StockpileBlock> CODEC = BlockBehaviour.simpleCodec(StockpileBlock::new);

    public StockpileBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StockpileBlockEntity stockpile)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            return depositCompatibleInventory(player, stockpile, stack) > 0 ? ItemInteractionResult.SUCCESS
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stockpile.canStore(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int inserted = stockpile.insert(stack, stack.getCount(), false);
        if (inserted > 0) {
            stack.shrink(inserted);
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StockpileBlockEntity stockpile)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return player.isShiftKeyDown() && !stockpile.isEmpty() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (player.isShiftKeyDown() && depositCompatibleInventory(player, stockpile, ItemStack.EMPTY) > 0) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof StockpileBlockEntity stockpile) || level.isClientSide) {
            return;
        }
        int amount = player.isShiftKeyDown() ? Integer.MAX_VALUE : 1;
        ItemStack extracted = stockpile.extract(amount, false);
        if (!extracted.isEmpty()) {
            player.getInventory().placeItemBackInInventory(extracted);
        }
    }

    private static int depositCompatibleInventory(Player player, StockpileBlockEntity stockpile, ItemStack seedStack) {
        ItemStack template = stockpile.isEmpty() ? seedStack : stockpile.getStoredStack();
        if (template.isEmpty()) {
            return 0;
        }
        int inserted = 0;
        for (ItemStack inventoryStack : player.getInventory().items) {
            inserted += depositCompatibleStack(stockpile, template, inventoryStack);
        }
        for (ItemStack offhandStack : player.getInventory().offhand) {
            inserted += depositCompatibleStack(stockpile, template, offhandStack);
        }
        return inserted;
    }

    private static int depositCompatibleStack(StockpileBlockEntity stockpile, ItemStack template, ItemStack stack) {
        if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(template, stack)) {
            return 0;
        }
        int inserted = stockpile.insert(stack, stack.getCount(), false);
        stack.shrink(inserted);
        return inserted;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level.getBlockEntity(pos) instanceof StockpileBlockEntity stockpile)) {
            return;
        }
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null) {
            stockpile.loadStoredData(data.copyTag(), level.registryAccess());
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return applyComponentsToDropStack(new ItemStack(ModBlocks.STOCKPILE_ITEM.get()), level.getBlockEntity(pos));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (!(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof StockpileBlockEntity stockpile)) {
            return super.getDrops(state, builder);
        }
        return ImmutableList.of(applyComponentsToDropStack(new ItemStack(ModBlocks.STOCKPILE_ITEM.get()), stockpile));
    }

    private ItemStack applyComponentsToDropStack(ItemStack stack, BlockEntity blockEntity) {
        if (blockEntity instanceof StockpileBlockEntity stockpile) {
            if (stockpile.isEmpty() || stockpile.getLevel() == null) {
                return stack;
            }
            CompoundTag tag = stockpile.saveStoredData(stockpile.getLevel().registryAccess());
            BlockEntity.addEntityType(tag, stockpile.getType());
            stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        }
        return stack;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<StockpileBlockEntity> getBlockEntityClass() {
        return StockpileBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends StockpileBlockEntity> getBlockEntityType() {
        return ModBlockEntities.STOCKPILE.get();
    }
}
