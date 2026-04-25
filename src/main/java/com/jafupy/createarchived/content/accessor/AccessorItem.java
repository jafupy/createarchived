package com.jafupy.createarchived.content.accessor;

import java.util.List;
import java.util.UUID;

import com.jafupy.createarchived.content.NetworkLinking;
import com.jafupy.createarchived.storage.NetworkLink;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Inventory;

public class AccessorItem extends Item {
    public AccessorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return NetworkLinking.tuneHeldItemFromBlock(context.getLevel(), context.getClickedPos(), context.getPlayer(), context.getItemInHand());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        UUID networkId = NetworkLink.get(stack).orElseGet(() -> {
            UUID created = UUID.randomUUID();
            NetworkLinking.assignFrequencyToInventory(player, created);
            player.displayClientMessage(Component.translatable("createarchived.network.created"), true);
            return created;
        });

        int accessorSlot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().selected;
        serverPlayer.openMenu(new SimpleMenuProvider(
                (containerId, inventory, ignored) -> new AccessorMenu(containerId, inventory, networkId, accessorSlot),
                Component.translatable("container.createarchived.accessor")), buffer -> {
                    buffer.writeUUID(networkId);
                    buffer.writeInt(accessorSlot);
                });
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return NetworkLink.get(stack).isPresent() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NetworkLink.get(stack).ifPresentOrElse(
                networkId -> tooltip.add(Component.translatable("createarchived.network.bound_to", networkId.toString()).withStyle(ChatFormatting.GRAY)),
                () -> tooltip.add(Component.translatable("createarchived.network.unbound_item").withStyle(ChatFormatting.DARK_GRAY)));
    }
}
