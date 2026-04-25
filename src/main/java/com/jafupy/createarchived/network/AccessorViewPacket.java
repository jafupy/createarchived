package com.jafupy.createarchived.network;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.AccessorMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AccessorViewPacket(int containerId, String searchQuery, int scrollOffset) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AccessorViewPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "accessor_view"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AccessorViewPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AccessorViewPacket::containerId,
            ByteBufCodecs.stringUtf8(50), AccessorViewPacket::searchQuery,
            ByteBufCodecs.VAR_INT, AccessorViewPacket::scrollOffset,
            AccessorViewPacket::new);

    public static void handle(AccessorViewPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (player.containerMenu.containerId != packet.containerId()
                || !(player.containerMenu instanceof AccessorMenu menu)) {
            return;
        }
        menu.setView(packet.searchQuery(), packet.scrollOffset());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
