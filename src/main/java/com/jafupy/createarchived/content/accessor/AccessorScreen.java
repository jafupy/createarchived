package com.jafupy.createarchived.content.accessor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.content.trains.station.NoShadowFontWrapper;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.AllKeys;
import com.jafupy.createarchived.foundation.gui.ModGuiTextures;
import com.jafupy.createarchived.network.AccessorViewPacket;
import com.jafupy.createarchived.network.AccessorPinPacket;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class AccessorScreen extends AbstractContainerScreen<AccessorMenu> {
    private static final AllGuiTextures NUMBERS = AllGuiTextures.NUMBERS;
    private EditBox searchBox;
    private int visibleRows;
    private int inventoryTextureY;

    public AccessorScreen(AccessorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = AccessorMenu.PANEL_WIDTH;
        titleLabelY = 4;
        inventoryLabelY = 10000;
    }

    @Override
    protected void init() {
        int slotSpacing = AccessorMenu.NETWORK_SLOT_SPACING;
        int headerH = ModGuiTextures.ACCESSOR_HEADER.getHeight();
        int bodyH = ModGuiTextures.ACCESSOR_BODY.getHeight();
        int inventoryTextureH = ModGuiTextures.ACCESSOR_PLAYER_INVENTORY.getHeight();
        visibleRows = Math.max(6, Math.min(16, (this.height - headerH - inventoryTextureH) / slotSpacing - 4));
        inventoryTextureY = headerH + visibleRows * bodyH - 2;
        imageHeight = inventoryTextureY + inventoryTextureH;

        super.init();

        int slotY = inventoryTextureY + 18;
        for (int i = AccessorMenu.NETWORK_SLOT_COUNT; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            int rel = i - AccessorMenu.NETWORK_SLOT_COUNT;
            if (rel < 27) {
                slot.y = slotY + (rel / 9) * 18;
            } else {
                slot.y = slotY + 58;
            }
        }

        searchBox = new EditBox(new NoShadowFontWrapper(font), leftPos + 71, topPos + 22, 100, 9,
                Component.translatable("gui.createarchived.search_items"));
        searchBox.setMaxLength(50);
        searchBox.setBordered(false);
        searchBox.setTextColor(0x4A2D31);
        searchBox.setValue(menu.getSearchQuery());
        addWidget(searchBox);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderArchiveCounts(graphics);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int y = topPos;
        ModGuiTextures.ACCESSOR_HEADER.render(graphics, leftPos, y);
        y += ModGuiTextures.ACCESSOR_HEADER.getHeight();
        for (int i = 0; i < visibleRows; i++) {
            ModGuiTextures.ACCESSOR_BODY.render(graphics, leftPos + AccessorMenu.BODY_TEXTURE_X, y);
            y += ModGuiTextures.ACCESSOR_BODY.getHeight();
        }
        ModGuiTextures.ACCESSOR_PLAYER_INVENTORY.render(graphics, leftPos + AccessorMenu.PLAYER_INVENTORY_TEXTURE_X,
                topPos + inventoryTextureY);

        Component headerTitle = title;
        graphics.drawString(font, headerTitle, leftPos + imageWidth / 2 - font.width(headerTitle) / 2, topPos + 4, 0x714A40, false);

        for (int i = 0; i < AccessorMenu.NETWORK_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.getItem().isEmpty()) {
                continue;
            }
            ModGuiTextures.ACCESSOR_SLOT.render(graphics, leftPos + slot.x - 1, topPos + slot.y - 1);
        }

        searchBox.render(graphics, mouseX, mouseY, partialTick);
        if (searchBox.getValue().isBlank() && !searchBox.isFocused()) {
            graphics.drawString(font, searchBox.getMessage(),
                    leftPos + imageWidth / 2 - font.width(searchBox.getMessage()) / 2, searchBox.getY(), 0xff4A2D31,
                    false);
        }

        renderScrollBar(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        int menuIndex = menu.slots.indexOf(slot);
        if (menuIndex >= 0 && menuIndex < AccessorMenu.NETWORK_SLOT_COUNT) {
            return;
        }
        super.renderSlotHighlight(graphics, slot, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setValue("");
            syncView(0);
            searchBox.setFocused(true);
            return true;
        }
        if (searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setFocused(true);
            return searchBox.mouseClicked(mouseX, mouseY, button);
        }
        int networkSlot = getHoveredNetworkSlot(mouseX, mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && networkSlot >= 0 && AllKeys.altDown()) {
            PacketDistributor.sendToServer(new AccessorPinPacket(menu.containerId, networkSlot));
            return true;
        }
        searchBox.setFocused(false);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (searchBox.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        if (!isMouseOverNetwork(mouseX, mouseY) || menu.getMaxScrollRows() == 0) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int direction = (int) (Math.ceil(Math.abs(scrollY)) * -Math.signum(scrollY));
        int newScroll = Mth.clamp(menu.getScrollOffset() + direction, 0, menu.getMaxScrollRows());
        if (newScroll != menu.getScrollOffset()) {
            syncView(newScroll);
        }
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!searchBox.isFocused()) {
            return super.charTyped(codePoint, modifiers);
        }
        String previous = searchBox.getValue();
        if (!searchBox.charTyped(codePoint, modifiers)) {
            return false;
        }
        if (!previous.equals(searchBox.getValue())) {
            syncView(0);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!searchBox.isFocused() && minecraft != null && minecraft.options.keyChat.matches(keyCode, scanCode)) {
            searchBox.setFocused(true);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER && searchBox.isFocused()) {
            searchBox.setFocused(false);
            return true;
        }
        if (!searchBox.isFocused()) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        String previous = searchBox.getValue();
        if (!searchBox.keyPressed(keyCode, scanCode, modifiers)) {
            return keyCode != GLFW.GLFW_KEY_ESCAPE || super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (!previous.equals(searchBox.getValue())) {
            syncView(0);
        }
        return true;
    }

    private boolean isMouseOverNetwork(double mouseX, double mouseY) {
        int x = leftPos + AccessorMenu.NETWORK_GRID_X - 4;
        int y = topPos + AccessorMenu.NETWORK_GRID_Y - 4;
        int width = 9 * AccessorMenu.NETWORK_SLOT_SPACING + 10;
        int height = visibleRows * AccessorMenu.NETWORK_SLOT_SPACING + 10;
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private int getHoveredNetworkSlot(double mouseX, double mouseY) {
        for (int i = 0; i < AccessorMenu.NETWORK_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                return i;
            }
        }
        return -1;
    }

    private void syncView(int scrollOffset) {
        String search = searchBox == null ? "" : searchBox.getValue();
        menu.setView(search, scrollOffset);
        PacketDistributor.sendToServer(new AccessorViewPacket(menu.containerId, search, scrollOffset));
    }

    private void renderScrollBar(GuiGraphics graphics) {
        int maxScroll = menu.getMaxScrollRows();
        if (maxScroll == 0) {
            return;
        }

        int windowH = visibleRows * AccessorMenu.NETWORK_SLOT_SPACING;
        int totalH = (maxScroll + visibleRows) * AccessorMenu.NETWORK_SLOT_SPACING;
        int barSize = Math.max(5, Mth.floor((float) windowH / totalH * (windowH - 2)));
        if (barSize >= windowH - 2) {
            return;
        }

        int barX = leftPos + AccessorMenu.NETWORK_GRID_X + 9 * AccessorMenu.NETWORK_SLOT_SPACING;
        int barY = topPos + AccessorMenu.NETWORK_GRID_Y - 2;
        int travel = windowH - 2 - barSize;
        int offset = maxScroll == 0 ? 0 : menu.getScrollOffset() * travel / maxScroll;
        graphics.pose().pushPose();
        graphics.pose().translate(0, offset, 0);
        ModGuiTextures pad = ModGuiTextures.ACCESSOR_SCROLL_PAD;
        graphics.blit(pad.location, barX, barY, pad.getWidth(), barSize, pad.getStartX(), pad.getStartY(),
                pad.getWidth(), pad.getHeight(), 256, 256);
        ModGuiTextures.ACCESSOR_SCROLL_TOP.render(graphics, barX, barY);
        if (barSize > 16) {
            ModGuiTextures.ACCESSOR_SCROLL_MID.render(graphics, barX, barY + barSize / 2 - 4);
        }
        ModGuiTextures.ACCESSOR_SCROLL_BOT.render(graphics, barX, barY + barSize - 5);
        graphics.pose().popPose();
    }

    private void renderArchiveCounts(GuiGraphics graphics) {
        for (int i = 0; i < AccessorMenu.NETWORK_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData == null || !customData.contains(AccessorMenu.ARCHIVE_COUNT_KEY)) {
                continue;
            }
            int count = (int) Math.min(BigItemStack.INF, customData.copyTag().getLong(AccessorMenu.ARCHIVE_COUNT_KEY));
            if (count > 1) {
                drawCreateItemCount(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, count);
            }
        }
    }

    private static void drawCreateItemCount(GuiGraphics graphics, int slotX, int slotY, int count) {
        String text = count >= 1000000 ? (count / 1000000) + "m"
                : count >= 10000 ? (count / 1000) + "k"
                : count >= 1000 ? ((count * 10) / 1000) / 10f + "k" : count >= 100 ? count + "" : " " + count;

        if (count >= BigItemStack.INF) {
            text = "+";
        }

        if (text.isBlank()) {
            return;
        }

        int x = (int) Math.floor(-text.length() * 2.5);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        for (char c : text.toCharArray()) {
            int index = c - '0';
            int xOffset = index * 6;
            int spriteWidth = NUMBERS.getWidth();

            switch (c) {
                case ' ':
                    x += 4;
                    continue;
                case '.':
                    spriteWidth = 3;
                    xOffset = 60;
                    break;
                case 'k':
                    xOffset = 64;
                    break;
                case 'm':
                    spriteWidth = 7;
                    xOffset = 70;
                    break;
                case '+':
                    spriteWidth = 9;
                    xOffset = 84;
                    break;
                default:
                    break;
            }

            graphics.blit(NUMBERS.location, slotX + 14 + x, slotY + 10, 0, NUMBERS.getStartX() + xOffset,
                    NUMBERS.getStartY(), spriteWidth, NUMBERS.getHeight(), 256, 256);
            x += spriteWidth - 1;
        }
        RenderSystem.enableDepthTest();
        graphics.pose().popPose();
    }
}
