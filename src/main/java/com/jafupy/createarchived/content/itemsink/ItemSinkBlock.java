package com.jafupy.createarchived.content.itemsink;

import com.jafupy.createarchived.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ItemSinkBlock extends Block implements IBE<ItemSinkBlockEntity> {
    public static final MapCodec<ItemSinkBlock> CODEC = BlockBehaviour.simpleCodec(ItemSinkBlock::new);

    public ItemSinkBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemSinkBlockEntity sink)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        int inserted = sink.insertItems(stack, stack.getCount(), false);
        if (inserted <= 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        stack.shrink(inserted);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemSinkBlockEntity sink)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return sink.getOutput().isEmpty() ? InteractionResult.PASS : InteractionResult.SUCCESS;
        }
        ItemStack extracted = sink.extractOutput(player.isShiftKeyDown() ? Integer.MAX_VALUE : 64, false);
        if (extracted.isEmpty()) {
            return InteractionResult.PASS;
        }
        player.getInventory().placeItemBackInInventory(extracted);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<ItemSinkBlockEntity> getBlockEntityClass() {
        return ItemSinkBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ItemSinkBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ITEM_SINK.get();
    }
}
