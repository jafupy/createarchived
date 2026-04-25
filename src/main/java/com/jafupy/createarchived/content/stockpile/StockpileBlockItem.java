package com.jafupy.createarchived.content.stockpile;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

public class StockpileBlockItem extends BlockItem {
    public StockpileBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains("StoredStack") || !tag.contains("StoredCount")) {
            return;
        }
        ItemStack.parse(context.registries(), tag.get("StoredStack"))
                .filter(stored -> !stored.isEmpty())
                .ifPresent(stored -> tooltip.add(Component.translatable("createarchived.stockpile.contents",
                        stored.getHoverName(), tag.getInt("StoredCount")).withStyle(ChatFormatting.GRAY)));
    }
}
