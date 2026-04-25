package com.jafupy.createarchived.content.controller;

import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.content.NetworkLinking;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;

public class NetworkControllerBlock extends KineticBlock implements IBE<NetworkControllerBlockEntity> {
    public static final MapCodec<NetworkControllerBlock> CODEC = BlockBehaviour.simpleCodec(NetworkControllerBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 1, 1, 15, 4, 15),
            Block.box(1, 0, 3, 3, 1, 15),
            Block.box(1, 0, 1, 13, 1, 3),
            Block.box(13, 0, 1, 15, 1, 13),
            Block.box(3, 0, 13, 15, 1, 15),
            Block.box(2, 4, 2, 14, 16, 14));

    public NetworkControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends NetworkControllerBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        NetworkLinking.copyLinkToBlockEntity(level, pos, stack);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult placedShaft = tryPlaceInputShaft(stack, level, pos, player, hand);
        if (placedShaft.consumesAction()) {
            return placedShaft;
        }
        InteractionResult result = NetworkLinking.tuneHeldItemFromBlock(level, pos, player, stack);
        return result.consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private ItemInteractionResult tryPlaceInputShaft(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (player == null || player.isShiftKeyDown() || !(stack.getItem() instanceof BlockItem) || !AllBlocks.SHAFT.isIn(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos shaftPos = pos.below();
        if (!level.getBlockState(shaftPos).canBeReplaced()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            BlockState shaftState = AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Y);
            level.setBlock(shaftPos, shaftState, Block.UPDATE_ALL);
            shaftState.getBlock().setPlacedBy(level, shaftPos, shaftState, player, stack);
            if (!player.isCreative()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    player.setItemInHand(hand, ItemStack.EMPTY);
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<NetworkControllerBlockEntity> getBlockEntityClass() {
        return NetworkControllerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends NetworkControllerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.NETWORK_CONTROLLER.get();
    }
}
