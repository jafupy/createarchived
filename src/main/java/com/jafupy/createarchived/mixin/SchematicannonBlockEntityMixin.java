package com.jafupy.createarchived.mixin;

import com.jafupy.createarchived.content.schematicannon.ArchiveSchematicannonItemHandler;
import com.jafupy.createarchived.content.schematicannon.ArchiveSchematicannonLink;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SchematicannonBlockEntity.class)
public class SchematicannonBlockEntityMixin {
    @Inject(method = "findInventories", at = @At("TAIL"), remap = false)
    private void createarchived$addBoundArchiveInventory(CallbackInfo ci) {
        SchematicannonBlockEntity schematicannon = (SchematicannonBlockEntity) (Object) this;
        if (ArchiveSchematicannonLink.get(schematicannon).isPresent()) {
            schematicannon.attachedInventories.add(new ArchiveSchematicannonItemHandler(schematicannon));
        }
    }
}
