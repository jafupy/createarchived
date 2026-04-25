package com.jafupy.createarchived.content.stockpile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;

public class StockpileRenderer implements BlockEntityRenderer<StockpileBlockEntity> {
    private static final AllGuiTextures NUMBERS = AllGuiTextures.NUMBERS;
    private static final float ITEM_PIXEL = 1 / 32f;
    private static final float NUMBER_PIXEL = 1 / 64f;

    public StockpileRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(StockpileBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, int packedOverlay) {
        if (be.isEmpty()) {
            return;
        }
        Direction facing = be.getBlockState().getValue(StockpileBlock.FACING);
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRotation(facing)));
        poseStack.translate(0, 0, -0.502);

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        poseStack.pushPose();
        poseStack.translate(-0.25, 0.25, 0);
        poseStack.scale(ITEM_PIXEL, -ITEM_PIXEL, ITEM_PIXEL);
        itemRenderer.renderStatic(be.getStoredStack().copyWithCount(1), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT,
                packedOverlay, poseStack, buffer, be.getLevel(), 0);
        poseStack.popPose();

        renderCount(poseStack, buffer, be.getStoredCount());

        poseStack.popPose();
    }

    private static float yRotation(Direction facing) {
        return switch (facing) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> -90;
            default -> 0;
        };
    }

    private static void renderCount(PoseStack poseStack, MultiBufferSource buffer, int count) {
        String text = formatCreateCount(count);
        if (text.isBlank()) {
            return;
        }

        int textWidth = measureCreateNumberWidth(text);
        float x = 0.25f - textWidth * NUMBER_PIXEL;
        float y = -0.25f + NUMBERS.getHeight() * NUMBER_PIXEL;
        VertexConsumer builder = buffer.getBuffer(RenderType.text(NUMBERS.location));
        Matrix4f matrix = poseStack.last().pose();

        for (char c : text.toCharArray()) {
            Glyph glyph = glyph(c);
            if (glyph.space()) {
                x += 4 * NUMBER_PIXEL;
                continue;
            }

            float width = glyph.width() * NUMBER_PIXEL;
            float height = NUMBERS.getHeight() * NUMBER_PIXEL;
            float u1 = (NUMBERS.getStartX() + glyph.xOffset()) / 256f;
            float u2 = (NUMBERS.getStartX() + glyph.xOffset() + glyph.width()) / 256f;
            float v1 = NUMBERS.getStartY() / 256f;
            float v2 = (NUMBERS.getStartY() + NUMBERS.getHeight()) / 256f;
            drawQuad(builder, matrix, x, y, x + width, y - height, u1, v1, u2, v2);
            x += (glyph.width() - 1) * NUMBER_PIXEL;
        }
    }

    private static void drawQuad(VertexConsumer builder, Matrix4f matrix, float x1, float y1, float x2, float y2,
            float u1, float v1, float u2, float v2) {
        builder.addVertex(matrix, x1, y2, -0.001f).setColor(255, 255, 255, 255).setUv(u1, v2)
                .setLight(LightTexture.FULL_BRIGHT);
        builder.addVertex(matrix, x2, y2, -0.001f).setColor(255, 255, 255, 255).setUv(u2, v2)
                .setLight(LightTexture.FULL_BRIGHT);
        builder.addVertex(matrix, x2, y1, -0.001f).setColor(255, 255, 255, 255).setUv(u2, v1)
                .setLight(LightTexture.FULL_BRIGHT);
        builder.addVertex(matrix, x1, y1, -0.001f).setColor(255, 255, 255, 255).setUv(u1, v1)
                .setLight(LightTexture.FULL_BRIGHT);
    }

    private static String formatCreateCount(int count) {
        String text = count >= 1000000 ? count / 1000000 + "m"
                : count >= 10000 ? count / 1000 + "k"
                        : count >= 1000 ? (count * 10) / 1000 / 10f + "k" : count >= 100 ? count + "" : " " + count;
        return count >= BigItemStack.INF ? "+" : text;
    }

    private static int measureCreateNumberWidth(String text) {
        int width = 0;
        for (char c : text.toCharArray()) {
            Glyph glyph = glyph(c);
            width += glyph.space() ? 4 : glyph.width() - 1;
        }
        return width;
    }

    private static Glyph glyph(char c) {
        int spriteWidth = NUMBERS.getWidth();
        int xOffset = (c - '0') * 6;

        switch (c) {
            case ' ':
                return new Glyph(0, 0, true);
            case '.':
                return new Glyph(3, 60, false);
            case 'k':
                return new Glyph(spriteWidth, 64, false);
            case 'm':
                return new Glyph(7, 70, false);
            case '+':
                return new Glyph(9, 84, false);
            default:
                return new Glyph(spriteWidth, xOffset, false);
        }
    }

    private record Glyph(int width, int xOffset, boolean space) {
    }
}
