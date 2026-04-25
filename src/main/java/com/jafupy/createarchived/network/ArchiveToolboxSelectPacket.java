package com.jafupy.createarchived.network;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.ArchiveAccessorLinks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArchiveToolboxSelectPacket(int accessorSlot, int hotbarSlot, ItemStack selectedStack) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ArchiveToolboxSelectPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_toolbox_select"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveToolboxSelectPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArchiveToolboxSelectPacket::accessorSlot,
            ByteBufCodecs.VAR_INT, ArchiveToolboxSelectPacket::hotbarSlot,
            ItemStack.OPTIONAL_STREAM_CODEC, ArchiveToolboxSelectPacket::selectedStack,
            ArchiveToolboxSelectPacket::new);

    public static void handle(ArchiveToolboxSelectPacket packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ArchiveAccessorLinks.equip(player, packet.accessorSlot(), packet.hotbarSlot(), packet.selectedStack());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
