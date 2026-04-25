package com.jafupy.createarchived.client;

import java.util.List;

import com.jafupy.createarchived.content.accessor.AccessorPins;
import com.jafupy.createarchived.network.ArchiveToolboxSelectPacket;
import com.jafupy.createarchived.network.ArchiveToolboxUnlinkPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.createmod.catnip.theme.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class ArchiveAccessorRadialMenu extends Screen {
    private static final int UNLINK = -5;

    private final int accessorSlot;
    private final List<ItemStack> pins;
    private final int hotbarSlot;
    private final boolean canUnlink;
    private int hoveredSlot = -1;
    private int scrollSlot;
    private boolean scrollMode;
    private int ticksOpen;

    protected ArchiveAccessorRadialMenu(int accessorSlot, List<ItemStack> pins, int hotbarSlot, boolean canUnlink) {
        super(Component.translatable("item.createarchived.archive_accessor"));
        this.accessorSlot = accessorSlot;
        this.pins = pins;
        this.hotbarSlot = hotbarSlot;
        this.canUnlink = canUnlink;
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

        graphics.pose().pushPose();
        graphics.pose().translate(width / 2f, height / 2f, 0);

        for (int slot = 0; slot < AccessorPins.PIN_COUNT; slot++) {
            ItemStack stack = slot < pins.size() ? pins.get(slot) : ItemStack.EMPTY;
            graphics.pose().pushPose();
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(slot * 45 - 45));
            graphics.pose().translate(0, -40 + (10 * (1 - fade) * (1 - fade)), 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(-slot * 45 + 45));
            graphics.pose().translate(-12, -12, 0);

            if (stack.isEmpty()) {
                AllGuiTextures.TOOLBELT_EMPTY_SLOT.render(graphics, 0, 0);
            } else {
                AllGuiTextures.TOOLBELT_SLOT.render(graphics, 0, 0);
                GuiGameElement.of(stack).at(3, 3).render(graphics);
                if (slot == selectedSlot()) {
                    AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(graphics, -1, -1);
                    tip = stack.getHoverName();
                }
            }

            graphics.pose().popPose();
        }

        if (canUnlink) {
            AllGuiTextures.TOOLBELT_SLOT.render(graphics, -12, -12);
            AllIcons.I_FLIP.render(graphics, -9, -9);
            if (hoveredSlot == UNLINK && !scrollMode) {
                AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(graphics, -13, -13);
                tip = Component.translatable("createarchived.archive_accessor.return").withStyle(ChatFormatting.GOLD);
            }
        }

        graphics.pose().popPose();

        if (tip != null) {
            renderTip(graphics, tip, fade);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Color color = Color.BLACK.scaleAlpha(Math.min(0.35F, (ticksOpen + AnimationTickHolder.getPartialTicks()) / 20f));
        graphics.fillGradient(0, 0, width, height, color.getRGB(), color.getRGB());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && select()) {
            ArchiveAccessorClientHandler.setCooldown(2);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Window window = minecraft.getWindow();
        double hoveredX = mouseX - window.getGuiScaledWidth() / 2.0;
        double hoveredY = mouseY - window.getGuiScaledHeight() / 2.0;
        double distance = hoveredX * hoveredX + hoveredY * hoveredY;
        if (distance > 150) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        scrollMode = true;
        scrollSlot = (((int) (scrollSlot - scrollY)) + AccessorPins.PIN_COUNT) % AccessorPins.PIN_COUNT;
        for (int i = 0; i < AccessorPins.PIN_COUNT; i++) {
            ItemStack stack = scrollSlot < pins.size() ? pins.get(scrollSlot) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                break;
            }
            scrollSlot -= Mth.sign(scrollY);
            scrollSlot = (scrollSlot + AccessorPins.PIN_COUNT) % AccessorPins.PIN_COUNT;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        KeyMapping[] hotbarBinds = minecraft.options.keyHotbarSlots;
        for (int i = 0; i < hotbarBinds.length && i < AccessorPins.PIN_COUNT; i++) {
            if (hotbarBinds[i].matches(keyCode, scanCode) && !pin(i).isEmpty()) {
                scrollMode = true;
                scrollSlot = i;
                select();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (AllKeys.TOOLBELT.getKeybind().isActiveAndMatches(key)) {
            select();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    private boolean select() {
        int selected = selectedSlot();
        if (selected == UNLINK) {
            PacketDistributor.sendToServer(new ArchiveToolboxUnlinkPacket(hotbarSlot));
            onClose();
            return true;
        }
        if (selected < 0 || pin(selected).isEmpty()) {
            onClose();
            return false;
        }
        PacketDistributor.sendToServer(new ArchiveToolboxSelectPacket(accessorSlot, hotbarSlot, pin(selected)));
        onClose();
        return true;
    }

    private int selectedSlot() {
        return scrollMode ? scrollSlot : hoveredSlot;
    }

    private ItemStack pin(int slot) {
        return slot >= 0 && slot < pins.size() ? pins.get(slot) : ItemStack.EMPTY;
    }

    private void updateHoveredSlot(int mouseX, int mouseY) {
        hoveredSlot = -1;
        Window window = minecraft.getWindow();
        float hoveredX = mouseX - window.getGuiScaledWidth() / 2f;
        float hoveredY = mouseY - window.getGuiScaledHeight() / 2f;
        float distance = hoveredX * hoveredX + hoveredY * hoveredY;
        if (distance > 25 && distance < 10000) {
            double angle = Math.toDegrees(Math.atan2(hoveredY, hoveredX));
            hoveredSlot = (Mth.floor((float) (angle + 360 + 180 - 22.5f)) % 360) / 45;
        }
        if (scrollMode && distance > 150) {
            scrollMode = false;
        }
        if (canUnlink && distance <= 150) {
            hoveredSlot = UNLINK;
        }
    }

    private void renderTip(GuiGraphics graphics, Component tip, float fade) {
        int alpha = (int) (Mth.clamp(fade, 0, 1) * 255.0F);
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
