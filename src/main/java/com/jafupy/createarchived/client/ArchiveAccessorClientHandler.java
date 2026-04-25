package com.jafupy.createarchived.client;

import java.util.List;
import java.util.Optional;

import org.lwjgl.glfw.GLFW;

import com.jafupy.createarchived.content.accessor.ArchiveAccessorLinks;
import com.jafupy.createarchived.content.accessor.ArchiveAccessorLinks.AccessorRef;
import com.jafupy.createarchived.content.accessor.ArchiveSelectionEntry;
import com.jafupy.createarchived.network.ArchiveToolboxContentsPacket;
import com.jafupy.createarchived.network.ArchiveToolboxRequestPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.createmod.catnip.gui.ScreenOpener;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;

public class ArchiveAccessorClientHandler {
    public static final LayeredDraw.Layer OVERLAY = ArchiveAccessorClientHandler::renderOverlay;

    private static final String DATA_KEY = "CreateArchivedData";
    private static final String STACK_KEY = "Stack";
    private static int cooldown;
    private static boolean pendingRadialMode;

    public static void handleContents(ArchiveToolboxContentsPacket packet) {
        if (pendingRadialMode) {
            pendingRadialMode = false;
            List<ItemStack> items = packet.entries().stream()
                    .limit(8)
                    .map(ArchiveSelectionEntry::stack)
                    .toList();
            ScreenOpener.open(new ArchiveAccessorRadialMenu(packet.accessorSlot(), items, packet.hotbarSlot(), packet.canUnlink()));
            return;
        }
        ScreenOpener.open(new ArchiveAccessorHoneycombScreen(packet.accessorSlot(), packet.hotbarSlot(),
                packet.canUnlink(), packet.entries()));
    }

    public static boolean isLinked(int hotbarSlot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Inventory.isHotbarSlot(hotbarSlot) || minecraft.player == null) {
            return false;
        }
        return getLinkedStack(minecraft.player, hotbarSlot).isPresent();
    }

    public static void clientTick() {
        if (cooldown > 0 && !AllKeys.TOOLBELT.isPressed()) {
            cooldown--;
        }
    }

    public static void onKeyInput(int key, boolean pressed, int modifiers) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || minecraft.gameMode == null || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }
        if (!pressed || cooldown > 0 || !AllKeys.TOOLBELT.doesModifierAndCodeMatch(key)) {
            return;
        }

        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }

        Optional<AccessorRef> accessor = ArchiveAccessorLinks.findFirstBoundAccessor(player.getInventory());
        if (accessor.isEmpty()) {
            return;
        }

        cooldown = 5;
        pendingRadialMode = (modifiers & GLFW.GLFW_MOD_ALT) != 0;
        PacketDistributor.sendToServer(new ArchiveToolboxRequestPacket(accessor.get().slot(), player.getInventory().selected));
    }

    public static void handleSyncData(CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        minecraft.player.getPersistentData().put(DATA_KEY, data);
    }

    public static void setCooldown(int value) {
        cooldown = value;
    }

    private static void renderOverlay(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || minecraft.options.hideGui || minecraft.player == null || minecraft.gameMode == null
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }

        int x = graphics.guiWidth() / 2 - 90;
        int y = graphics.guiHeight() - 23;
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (getLinkedStack(minecraft.player, slot).isEmpty()) {
                continue;
            }
            boolean selected = minecraft.player.getInventory().selected == slot;
            int offset = selected ? 1 : 0;
            AllGuiTextures texture = selected ? AllGuiTextures.TOOLBELT_SELECTED_ON : AllGuiTextures.TOOLBELT_HOTBAR_ON;
            texture.render(graphics, x + 20 * slot - offset, y + offset);
        }
        poseStack.popPose();
    }

    private static Optional<ItemStack> getLinkedStack(LocalPlayer player, int hotbarSlot) {
        String slotKey = String.valueOf(hotbarSlot);
        CompoundTag data = player.getPersistentData().getCompound(DATA_KEY);
        if (!data.contains(slotKey)) {
            return Optional.empty();
        }
        CompoundTag link = data.getCompound(slotKey);
        return ItemStack.parse(player.registryAccess(), link.get(STACK_KEY))
                .filter(stack -> !stack.isEmpty())
                .map(stack -> stack.copyWithCount(1));
    }
}
