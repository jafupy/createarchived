package com.jafupy.createarchived.client;

import java.util.List;
import java.util.Optional;

import org.lwjgl.glfw.GLFW;

import com.jafupy.createarchived.content.accessor.ArchiveSelectionEntry;
import com.jafupy.createarchived.network.ArchiveToolboxSelectPacket;
import com.jafupy.createarchived.network.ArchiveToolboxUnlinkPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllKeys;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.theme.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class ArchiveAccessorHoneycombScreen extends Screen {
    private static final int UNEQUIP = -5;
    private static final float BASE_RADIUS = 40;
    private static final float RING_STEP = 28;

    private final int accessorSlot;
    private final int hotbarSlot;
    private final boolean canUnlink;
    private final List<ArchiveSelectionEntry> allEntries;

    private int ticksOpen;
    private int hoveredSlot = -1;
    private boolean scrollMode;
    private int scrollSlot;
    private int page;
    private int maxPage;
    private int visibleRings;

    public ArchiveAccessorHoneycombScreen(int accessorSlot, int hotbarSlot, boolean canUnlink,
            List<ArchiveSelectionEntry> entries) {
        super(Component.translatable("item.createarchived.accessor"));
        this.accessorSlot = accessorSlot;
        this.hotbarSlot = hotbarSlot;
        this.canUnlink = canUnlink;
        this.allEntries = List.copyOf(entries);
    }

    @Override
    protected void init() {
        super.init();
        visibleRings = maxVisibleRings();
        maxPage = Math.max(0, Mth.ceil(allEntries.size() / (float) pageSize()) - 1);
        page = Mth.clamp(page, 0, maxPage);
        scrollSlot = 0;
        scrollMode = false;
    }

    @Override
    public void tick() {
        ticksOpen++;
        super.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        updateHoveredSlot(mouseX, mouseY);

        float fade = Mth.clamp((ticksOpen + AnimationTickHolder.getPartialTicks()) / 10f, 1 / 512f, 1);
        Component tip = null;

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(width / 2f, height / 2f, 0);

        if (allEntries.isEmpty()) {
            tip = Component.translatable("createarchived.accessor.no_results");
        } else {
            int startIndex = page * pageSize();
            int endIndex = Math.min(allEntries.size(), startIndex + pageSize());
            int runningVisibleSlot = 0;
            for (int ring = 0; ring < visibleRings; ring++) {
                int slotsInRing = slotsInRing(ring);
                int ringStart = startIndex + runningVisibleSlot;
                if (ringStart >= endIndex) {
                    break;
                }
                float angleStep = 360f / slotsInRing;
                for (int slotInRing = 0; slotInRing < slotsInRing; slotInRing++) {
                    int visibleSlot = runningVisibleSlot + slotInRing;
                    int entryIndex = startIndex + visibleSlot;
                    if (entryIndex >= endIndex) {
                        break;
                    }

                    poseStack.pushPose();
                    TransformStack.of(poseStack)
                            .rotateZDegrees(slotInRing * angleStep - 90)
                            .translate(0, -(BASE_RADIUS + ring * RING_STEP) + (10 * (1 - fade) * (1 - fade)), 0)
                            .rotateZDegrees(-slotInRing * angleStep + 90);
                    poseStack.translate(-12, -12, 0);

                    ArchiveSelectionEntry entry = allEntries.get(entryIndex);
                    AllGuiTextures.TOOLBELT_SLOT.render(graphics, 0, 0);
                    GuiGameElement.of(entry.stack()).at(3, 3).render(graphics);
                    drawCount(graphics, entry.count());
                    if (visibleSlot == selectedSlot()) {
                        AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(graphics, -1, -1);
                        tip = tooltipFor(entry);
                    }

                    poseStack.popPose();
                }
                runningVisibleSlot += slotsInRing;
            }
        }

        if (canUnlink) {
            poseStack.pushPose();
            AllGuiTextures.TOOLBELT_SLOT.render(graphics, -12, -12);
            AllIcons.I_DISABLE.render(graphics, -9, -9);
            if (!scrollMode && hoveredSlot == UNEQUIP) {
                AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(graphics, -13, -13);
                tip = Component.translatable("createarchived.archive_accessor.return").withStyle(ChatFormatting.GOLD);
            }
            poseStack.popPose();
        }

        poseStack.popPose();

        if (tip != null) {
            renderTip(graphics, tip, fade);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Color color = Color.BLACK.scaleAlpha(Math.min(0.18F, (ticksOpen + AnimationTickHolder.getPartialTicks()) / 20f));
        graphics.fillGradient(0, 0, width, height, color.getRGB(), color.getRGB());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (selectedSlot() == UNEQUIP) {
                PacketDistributor.sendToServer(new ArchiveToolboxUnlinkPacket(hotbarSlot));
                onClose();
                return true;
            }
            if (selectedSlot() >= 0) {
                selectSlot(selectedSlot());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Window window = minecraft.getWindow();
        double hoveredX = mouseX - window.getGuiScaledWidth() / 2.0;
        double hoveredY = mouseY - window.getGuiScaledHeight() / 2.0;
        double distance = hoveredX * hoveredX + hoveredY * hoveredY;
        if (distance > maxRadiusSquared()) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        if (maxPage > 0) {
            int newPage = Mth.clamp(page + (int) Math.signum(-scrollY), 0, maxPage);
            if (newPage != page) {
                page = newPage;
                scrollMode = false;
                return true;
            }
        }

        scrollMode = true;
        int slotCount = Math.max(1, Math.min(pageSize(), allEntries.size() - page * pageSize()));
        scrollSlot = (((int) (scrollSlot - scrollY)) + slotCount) % slotCount;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }

        KeyMapping[] hotbarBinds = minecraft.options.keyHotbarSlots;
        int slotCount = Math.min(slotsInRing(0), Math.max(0, allEntries.size() - page * pageSize()));
        for (int i = 0; i < hotbarBinds.length && i < slotCount; i++) {
            if (hotbarBinds[i].matches(keyCode, scanCode)) {
                scrollMode = true;
                scrollSlot = i;
                selectSlot(i);
                return true;
            }
        }

        if (AllKeys.TOOLBELT.getKeybind().matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (AllKeys.TOOLBELT.getKeybind().isActiveAndMatches(key)) {
            if (selectedSlot() == UNEQUIP) {
                PacketDistributor.sendToServer(new ArchiveToolboxUnlinkPacket(hotbarSlot));
            } else if (selectedSlot() >= 0) {
                selectSlot(selectedSlot());
                return true;
            }
            onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ArchiveAccessorClientHandler.setCooldown(4);
        super.onClose();
    }

    private void updateHoveredSlot(int mouseX, int mouseY) {
        hoveredSlot = -1;
        Window window = minecraft.getWindow();
        float hoveredX = mouseX - window.getGuiScaledWidth() / 2f;
        float hoveredY = mouseY - window.getGuiScaledHeight() / 2f;

        float distance = hoveredX * hoveredX + hoveredY * hoveredY;
        if (canUnlink && distance <= 150) {
            hoveredSlot = UNEQUIP;
        } else if (distance > 25 && distance < maxRadiusSquared()) {
            int ring = ringForDistance((float) Math.sqrt(distance));
            int slotsInRing = slotsInRing(ring);
            float angleStep = 360f / slotsInRing;
            float angle = (AngleHelper.deg(Mth.atan2(hoveredY, hoveredX)) + 360 + 180 - angleStep / 2f) % 360;
            int sector = Mth.floor(angle / angleStep);
            int candidate = slotsBeforeRing(ring) + sector;
            if (candidate < visibleEntryCount()) {
                hoveredSlot = candidate;
            }
        }

        if (scrollMode && distance > maxRadiusSquared()) {
            scrollMode = false;
        }
    }

    private int ringForDistance(float distance) {
        for (int ring = 0; ring < visibleRings; ring++) {
            float radius = BASE_RADIUS + ring * RING_STEP;
            if (distance <= radius + 18) {
                return ring;
            }
        }
        return visibleRings - 1;
    }

    private int selectedSlot() {
        return scrollMode ? scrollSlot : hoveredSlot;
    }

    private void selectSlot(int visibleSlot) {
        int entryIndex = page * pageSize() + visibleSlot;
        if (entryIndex < 0 || entryIndex >= allEntries.size()) {
            onClose();
            return;
        }
        PacketDistributor.sendToServer(
                new ArchiveToolboxSelectPacket(accessorSlot, hotbarSlot, allEntries.get(entryIndex).stack()));
        onClose();
    }

    private int maxVisibleRings() {
        int maxByWidth = Math.max(1, (int) ((width / 2f - 32f) - BASE_RADIUS) / (int) RING_STEP + 1);
        int maxByHeight = Math.max(1, (int) ((height / 2f - 48f) - BASE_RADIUS) / (int) RING_STEP + 1);
        return Math.max(1, Math.min(maxByWidth, maxByHeight));
    }

    private int pageSize() {
        int total = 0;
        for (int ring = 0; ring < visibleRings; ring++) {
            total += slotsInRing(ring);
        }
        return total;
    }

    private int visibleEntryCount() {
        return Math.min(pageSize(), Math.max(0, allEntries.size() - page * pageSize()));
    }

    private float maxRadiusSquared() {
        float radius = BASE_RADIUS + (Math.max(0, visibleRings - 1) * RING_STEP) + 24;
        return radius * radius;
    }

    private int slotsInRing(int ring) {
        return 8 * (ring + 1);
    }

    private int slotsBeforeRing(int ring) {
        int total = 0;
        for (int i = 0; i < ring; i++) {
            total += slotsInRing(i);
        }
        return total;
    }

    private Component tooltipFor(ArchiveSelectionEntry entry) {
        return Component.literal(entry.stack().getHoverName().getString() + " ")
                .append(Component.literal("(" + formatCount(entry.count()) + ")").withStyle(ChatFormatting.GOLD));
    }

    private String formatCount(long count) {
        if (count >= BigItemStack.INF) {
            return "+";
        }
        if (count >= 1_000_000) {
            return (count / 1_000_000) + "m";
        }
        if (count >= 10_000) {
            return (count / 1_000) + "k";
        }
        if (count >= 1000) {
            return (((count * 10) / 1000) / 10f) + "k";
        }
        return Long.toString(count);
    }

    private void drawCount(GuiGraphics graphics, long count) {
        String text = formatCount(count);
        int textWidth = font.width(text);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(font, text, 10 - textWidth, 16, 0xFFFFFF, false);
        graphics.pose().popPose();
    }

    private void renderTip(GuiGraphics graphics, Component tip, float fade) {
        int alpha = Math.min(255, (int) (fade * 255.0F));
        if (alpha <= 8) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2f, height - 68, 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int textWidth = font.width(tip);
        graphics.drawString(font, tip, Math.round(-textWidth / 2f), -4, 0xFFFFFF | (alpha << 24), false);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }
}
