package com.jafupy.createarchived.mixin;

import com.jafupy.createarchived.content.schematicannon.ArchiveSchematicannonLink;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;

@Mixin(SchematicannonRenderer.class)
public class SchematicannonRendererMixin {
    @Inject(method = "renderSafe", at = @At("TAIL"), remap = false)
    private void createarchived$renderBoundGlint(SchematicannonBlockEntity blockEntity, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (ArchiveSchematicannonLink.get(blockEntity).isEmpty()) {
            return;
        }

        MultiBufferSource glintBuffer = new MultiBufferSource() {
            @Override
            public VertexConsumer getBuffer(RenderType renderType) {
                return ItemRenderer.getFoilBufferDirect(buffer, renderType, true, true);
            }
        };
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blockEntity.getBlockState(), poseStack, glintBuffer, light, overlay);
    }
}
