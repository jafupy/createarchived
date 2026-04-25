package com.jafupy.createarchived.network;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.ArchiveAccessorLinks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArchiveToolboxRequestPacket(int accessorSlot, int hotbarSlot) implements CustomPacketPayload {
    public static final Type<ArchiveToolboxRequestPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_toolbox_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveToolboxRequestPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArchiveToolboxRequestPacket::accessorSlot,
            ByteBufCodecs.VAR_INT, ArchiveToolboxRequestPacket::hotbarSlot,
            ArchiveToolboxRequestPacket::new);

    public static void handle(ArchiveToolboxRequestPacket packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ArchiveAccessorLinks.sendSelectionScreen(player, packet.accessorSlot(), packet.hotbarSlot());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
