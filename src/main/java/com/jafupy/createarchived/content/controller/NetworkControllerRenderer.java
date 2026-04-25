package com.jafupy.createarchived.content.controller;

import com.jafupy.createarchived.client.ModPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

public class NetworkControllerRenderer implements BlockEntityRenderer<NetworkControllerBlockEntity> {
    public NetworkControllerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NetworkControllerBlockEntity be, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, int packedOverlay) {
        SuperByteBuffer shaft = CachedBuffers.partialFacing(ModPartialModels.ARCHIVE_CONTROLLER_SHAFT_STUB,
                be.getBlockState(), Direction.DOWN);
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y);

        KineticBlockEntityRenderer.kineticRotationTransform(shaft, be, Direction.Axis.Y, angle, packedLight);
        shaft.renderInto(poseStack, buffer.getBuffer(RenderType.cutoutMipped()));
    }
}
