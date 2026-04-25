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

public record ArchiveToolboxUnlinkPacket(int hotbarSlot) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ArchiveToolboxUnlinkPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_toolbox_unlink"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveToolboxUnlinkPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArchiveToolboxUnlinkPacket::hotbarSlot,
            ArchiveToolboxUnlinkPacket::new);

    public static void handle(ArchiveToolboxUnlinkPacket packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ArchiveAccessorLinks.unlink(player, packet.hotbarSlot());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
