package com.jafupy.createarchived.content.gauge;

import java.util.UUID;

import org.jetbrains.annotations.NotNull;

import com.jafupy.createarchived.content.NetworkLinking;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.registry.ModBlocks;
import com.jafupy.createarchived.storage.NetworkLink;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ArchiveGaugeBlock extends FaceAttachedHorizontalDirectionalBlock
        implements ProperWaterloggedBlock, IBE<ArchiveGaugeBlockEntity> {
    public static final MapCodec<ArchiveGaugeBlock> CODEC = simpleCodec(ArchiveGaugeBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public ArchiveGaugeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(WATERLOGGED, false)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACE, FACING, WATERLOGGED, POWERED));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return FactoryPanelBlock.canAttachLenient(level, pos, getConnectedDirection(state).getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState stateForPlacement = super.getStateForPlacement(context);
        if (stateForPlacement == null) {
            return null;
        }
        if (stateForPlacement.getValue(FACE) == AttachFace.FLOOR) {
            stateForPlacement = stateForPlacement.setValue(FACING, stateForPlacement.getValue(FACING).getOpposite());
        }
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            stateForPlacement = existing;
        }
        return withWater(stateForPlacement, context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer == null) {
            return;
        }
        double range = placer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE) + 1;
        HitResult hitResult = placer.pick(range, 1, false);
        Vec3 location = hitResult.getLocation();
        PanelSlot initialSlot = FactoryPanelBlock.getTargetedSlot(pos, state, location);
        UUID network = NetworkLink.get(stack).orElse(null);
        withBlockEntityDo(level, pos, be -> be.addPanel(initialSlot, network));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (player == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        PanelSlot slot = FactoryPanelBlock.getTargetedSlot(pos, state, hitResult.getLocation());

        if (stack.is(ModBlocks.ARCHIVE_GAUGE_ITEM.get())) {
            if (!level.isClientSide) {
                UUID network = NetworkLink.get(stack).orElse(null);
                withBlockEntityDo(level, pos, be -> {
                    if (!be.addPanel(slot, network)) {
                        return;
                    }
                    level.playSound(null, pos, soundType.getPlaceSound(), SoundSource.BLOCKS);
                    if (!player.isCreative()) {
                        stack.shrink(1);
                        if (stack.isEmpty()) {
                            player.setItemInHand(hand, ItemStack.EMPTY);
                        }
                    }
                });
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        InteractionResult linkResult = NetworkLinking.tuneHeldItemFromBlock(level, pos, player, stack);
        if (linkResult.consumesAction()) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!stack.isEmpty()) {
            if (!level.isClientSide) {
                withBlockEntityDo(level, pos, gauge -> {
                    gauge.setFilter(slot, stack);
                    player.displayClientMessage(gauge.status(slot), true);
                });
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        PanelSlot slot = FactoryPanelBlock.getTargetedSlot(pos, state, hit.getLocation());
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, gauge -> {
                if (player.isShiftKeyDown()) {
                    gauge.clearFilter(slot);
                }
                player.displayClientMessage(gauge.status(slot), true);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(ModBlocks.ARCHIVE_GAUGE_ITEM.get())) {
            return false;
        }
        ArchiveGaugeBlockEntity be = getBlockEntity(context.getLevel(), context.getClickedPos());
        if (be == null) {
            return false;
        }
        PanelSlot slot = FactoryPanelBlock.getTargetedSlot(context.getClickedPos(), state, context.getClickLocation());
        return !be.panels.get(slot).isActive();
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        if (tryDestroySubPanelFirst(state, level, pos, player)) {
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    private boolean tryDestroySubPanelFirst(BlockState state, Level level, BlockPos pos, Player player) {
        double range = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE) + 1;
        HitResult hitResult = player.pick(range, 1, false);
        PanelSlot destroyedSlot = FactoryPanelBlock.getTargetedSlot(pos, state, hitResult.getLocation());
        return InteractionResult.SUCCESS == onBlockEntityUse(level, pos, gauge -> {
            if (gauge.activePanels() < 2) {
                return InteractionResult.FAIL;
            }
            if (!gauge.removePanel(destroyedSlot)) {
                return InteractionResult.FAIL;
            }
            if (!player.isCreative()) {
                popResource(level, pos, new ItemStack(ModBlocks.ARCHIVE_GAUGE_ITEM.get()));
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) && getConnectedDirection(state) == side ? 15 : 0;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() == null) {
            return getShape(state, level, pos, context);
        }
        return Shapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        ArchiveGaugeBlockEntity be = getBlockEntity(level, pos);
        if (be != null) {
            return be.getShape();
        }
        return AllShapes.FACTORY_PANEL_FALLBACK.get(getConnectedDirection(state));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level,
            BlockPos currentPos, BlockPos facingPos) {
        updateWater(level, state, currentPos);
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return fluidState(state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<ArchiveGaugeBlockEntity> getBlockEntityClass() {
        return ArchiveGaugeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArchiveGaugeBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ARCHIVE_GAUGE.get();
    }

    @Override
    protected @NotNull MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
