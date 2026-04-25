package com.jafupy.createarchived.mixin;

import com.jafupy.createarchived.storage.NetworkLink;
import com.simibubi.create.AllBlocks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Mixin(Item.class)
public class ItemMixin {
    @Inject(method = "isFoil", at = @At("HEAD"), cancellable = true)
    private void createarchived$boundSchematicannonFoil(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (AllBlocks.SCHEMATICANNON.isIn(stack) && NetworkLink.get(stack).isPresent()) {
            cir.setReturnValue(true);
        }
    }
}
