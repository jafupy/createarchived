package com.jafupy.createarchived.content.reader;

import com.jafupy.createarchived.content.NetworkLinking;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ArchiveReaderBlock extends Block implements IBE<ArchiveReaderBlockEntity> {
    public static final MapCodec<ArchiveReaderBlock> CODEC = BlockBehaviour.simpleCodec(ArchiveReaderBlock::new);

    public ArchiveReaderBlock(Properties properties) {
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
            InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = NetworkLinking.tuneHeldItemFromBlock(level, pos, player, stack);
        return result.consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        NetworkLinking.copyLinkToBlockEntity(level, pos, stack);
    }

    @Override
    public Class<ArchiveReaderBlockEntity> getBlockEntityClass() {
        return ArchiveReaderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArchiveReaderBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ARCHIVE_READER.get();
    }
}
