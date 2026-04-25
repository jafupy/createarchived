package com.jafupy.createarchived.content;

import com.jafupy.createarchived.storage.NetworkLink;
import com.jafupy.createarchived.registry.ModBlocks;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class NetworkBoundBlockItem extends LogisticallyLinkedBlockItem {
    public NetworkBoundBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().getBlockState(context.getClickedPos()).is(ModBlocks.ARCHIVE_GAUGE.get())
                && context.getItemInHand().is(ModBlocks.ARCHIVE_GAUGE_ITEM.get())) {
            return super.useOn(context);
        }
        InteractionResult tuned = NetworkLinking.tuneHeldItemFromBlock(context.getLevel(), context.getClickedPos(), context.getPlayer(), context.getItemInHand());
        if (tuned.consumesAction()) {
            return tuned;
        }
        return super.useOn(context);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return NetworkLink.get(stack).isPresent() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NetworkLink.get(stack).ifPresentOrElse(
                networkId -> tooltip.add(Component.translatable("createarchived.network.bound_to", networkId.toString()).withStyle(ChatFormatting.GRAY)),
                () -> tooltip.add(Component.translatable("createarchived.network.unbound").withStyle(ChatFormatting.DARK_GRAY)));
    }
}
