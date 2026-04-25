package com.jafupy.createarchived.client;

import java.util.Optional;
import java.util.UUID;

import com.jafupy.createarchived.storage.NetworkLink;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public class ArchiveLinkOverlay {
    private static final int RANGE = 64;

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        Optional<UUID> networkId = heldNetwork(minecraft.player.getMainHandItem())
                .or(() -> heldNetwork(minecraft.player.getOffhandItem()));
        if (networkId.isEmpty()) {
            return;
        }

        BlockPos center = minecraft.player.blockPosition();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        for (LogisticallyLinkedBehaviour behaviour : LogisticallyLinkedBehaviour.getAllPresent(networkId.get(), false, true)) {
            BlockPos pos = behaviour.blockEntity.getBlockPos();
            if (!center.closerThan(pos, RANGE)) {
                continue;
            }
            VoxelShape shape = behaviour.blockEntity.getBlockState().getShape(minecraft.level, pos);
            if (shape.isEmpty()) {
                continue;
            }
            for (AABB aabb : shape.toAabbs()) {
                LevelRenderer.renderLineBox(poseStack, lines, aabb.inflate(-1 / 128f).move(pos), 0.44F, 0.55F, 0.68F, 0.9F);
            }
        }
        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static Optional<UUID> heldNetwork(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : NetworkLink.get(stack);
    }
}
